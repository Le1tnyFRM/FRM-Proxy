/*
 * This file is part of FRMProxy - https://github.com/RaphiMC/FRMProxy
 * Copyright (C) 2021-2026 RK_01/RaphiMC and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.le1tny.frmproxy;

import io.netty.channel.Channel;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.ResourceLeakDetector;
import io.netty.util.concurrent.GlobalEventExecutor;
import io.netty.util.internal.PlatformDependent;
import net.lenni0451.classtransform.TransformerManager;
import net.lenni0451.classtransform.additionalclassprovider.GuavaClassPathProvider;
import net.lenni0451.classtransform.mixinstranslator.MixinsTranslator;
import net.lenni0451.classtransform.utils.loader.EnumLoaderPriority;
import net.lenni0451.classtransform.utils.loader.InjectionClassLoader;
import net.lenni0451.classtransform.utils.tree.IClassProvider;
import net.lenni0451.lambdaevents.LambdaManager;
import net.lenni0451.lambdaevents.generator.LambdaMetaFactoryGenerator;
import net.lenni0451.reflect.Agents;
import net.lenni0451.reflect.ClassLoaders;
import net.lenni0451.reflect.JavaBypass;
import net.lenni0451.reflect.Methods;
import net.raphimc.netminecraft.constants.MCPipeline;
import net.raphimc.netminecraft.netty.connection.NetServer;
import com.le1tny.frmproxy.cli.ConsoleHandler;
import com.le1tny.frmproxy.plugins.PluginManager;
import com.le1tny.frmproxy.plugins.events.Client2ProxyHandlerCreationEvent;
import com.le1tny.frmproxy.plugins.events.ProxyStartEvent;
import com.le1tny.frmproxy.plugins.events.ProxyStopEvent;
import com.le1tny.frmproxy.plugins.events.FRMProxyLoadedEvent;
import com.le1tny.frmproxy.protocoltranslator.ProtocolTranslator;
import com.le1tny.frmproxy.protocoltranslator.frmproxy.FRMProxyConfig;
import com.le1tny.frmproxy.proxy.client2proxy.Client2ProxyChannelInitializer;
import com.le1tny.frmproxy.proxy.client2proxy.Client2ProxyHandler;
import com.le1tny.frmproxy.proxy.session.ProxyConnection;
import com.le1tny.frmproxy.saves.SaveManager;
import com.le1tny.frmproxy.tasks.SystemRequirementsCheck;
import com.le1tny.frmproxy.tasks.UpdateCheckTask;
import com.le1tny.frmproxy.ui.SplashScreen;
import com.le1tny.frmproxy.ui.FRMProxyWindow;
import com.le1tny.frmproxy.util.AddressUtil;
import com.le1tny.frmproxy.util.ClassLoaderPriorityUtil;
import com.le1tny.frmproxy.util.JarUtil;
import com.le1tny.frmproxy.util.logging.Logger;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class FRMProxy {

    public static final String VERSION = "${version}";
    public static final String IMPL_VERSION = "git-FRMProxy-${version}:${commit_hash}";

    public static final LambdaManager EVENT_MANAGER = LambdaManager.threadSafe(new LambdaMetaFactoryGenerator(JavaBypass.TRUSTED_LOOKUP));
    private static /*final*/ File CWD;
    private static /*final*/ PluginManager PLUGIN_MANAGER;
    private static /*final*/ SaveManager SAVE_MANAGER;
    private static /*final*/ FRMProxyConfig CONFIG;
    private static /*final*/ ChannelGroup CLIENT_CHANNELS;

    private static Instrumentation instrumentation;
    private static NetServer currentProxyServer;
    private static FRMProxyWindow frmProxyWindow;
    private static JFrame foregroundWindow;

    public static void agentmain(final String args, final Instrumentation instrumentation) {
        FRMProxy.instrumentation = instrumentation;
    }

    public static void main(String[] args) throws Throwable {
        final IClassProvider classProvider = new GuavaClassPathProvider();
        final TransformerManager transformerManager = new TransformerManager(classProvider);
        transformerManager.addTransformerPreprocessor(new MixinsTranslator());
        transformerManager.addTransformer("com.le1tny.frmproxy.injection.mixins.**");
        if (instrumentation != null) {
            transformerManager.hookInstrumentation(instrumentation);
            injectedMain("Launcher Agent", args);
            return;
        }
        try {
            transformerManager.hookInstrumentation(Agents.getInstrumentation());
        } catch (Throwable t) {
            final InjectionClassLoader injectionClassLoader = new InjectionClassLoader(transformerManager, ClassLoaders.getSystemClassPath());
            injectionClassLoader.setPriority(EnumLoaderPriority.PARENT_FIRST);
            Thread.currentThread().setContextClassLoader(injectionClassLoader);
            Methods.invoke(null, Methods.getDeclaredMethod(injectionClassLoader.loadClass(FRMProxy.class.getName()), "injectedMain", String.class, String[].class), "Injection ClassLoader", args);
            return;
        }
        injectedMain("Runtime Agent", args);
    }

    public static void injectedMain(final String injectionMethod, final String[] args) throws InterruptedException, IOException, InvocationTargetException {
        final boolean useUI = args.length == 0 && !GraphicsEnvironment.isHeadless();
        final boolean useConfig = args.length == 2 && args[0].equals("config");
        final boolean useCLI = args.length > 0 && args[0].equals("cli");

        final List<File> potentialCwds = new ArrayList<>();
        if (System.getenv("VP_RUN_DIR") != null) {
            potentialCwds.add(new File(System.getenv("VP_RUN_DIR")));
        }
        potentialCwds.add(new File(System.getProperty("user.dir")));
        potentialCwds.add(new File("."));
        JarUtil.getJarFile().map(File::getParentFile).ifPresent(potentialCwds::add);

        final List<File> failedCwds = new ArrayList<>();
        for (File potentialCwd : potentialCwds) {
            if (potentialCwd.isDirectory()) {
                if (Files.isWritable(potentialCwd.toPath())) {
                    CWD = potentialCwd;
                    break;
                }
            }
            failedCwds.add(potentialCwd);
        }
        if (CWD == null) { // Backup strategy for weird permission setups: Attempt to write a dummy file to check if the directory is writable
            for (File potentialCwd : potentialCwds) {
                if (potentialCwd.isDirectory()) {
                    try {
                        final Path testFile = new File(potentialCwd, "frmproxy_writable_test.txt").toPath();
                        Files.deleteIfExists(testFile);
                        Files.writeString(testFile, "This is just a test. This file can be deleted.");
                        Files.deleteIfExists(testFile);
                        CWD = potentialCwd;
                        break;
                    } catch (IOException ignored) {
                    }
                }
            }
        }
        if (CWD != null) {
            System.setProperty("user.dir", CWD.getAbsolutePath());
        } else if (useUI) {
            JOptionPane.showMessageDialog(null, "Could not find a suitable directory to use as working directory. Make sure that the current folder is writeable.", "FRMProxy", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        } else {
            System.err.println("Could not find a suitable directory to use as working directory. Make sure that the current folder is writeable.");
            System.err.println("Attempted to use the following directories:");
            for (File failedCwd : failedCwds) {
                System.err.println("\t- " + failedCwd.getAbsolutePath());
            }
            System.exit(1);
        }

        Logger.setup();
        if (!useUI && !useConfig && !useCLI) {
            final String fileName = JarUtil.getJarFile().map(File::getName).orElse("FRMProxy.jar");
            Logger.LOGGER.info("Usage: java -jar " + fileName + " | Starts FRMProxy in graphical mode if available");
            Logger.LOGGER.info("Usage: java -jar " + fileName + " config <config file> | Starts FRMProxy with the specified config file");
            Logger.LOGGER.info("Usage: java -jar " + fileName + " cli --help | Starts FRMProxy in CLI mode");
            System.exit(1);
        }

        Logger.LOGGER.info("Initializing FRMProxy {} v{} ({}) (Injected using {})...", useUI ? "GUI" : "CLI", VERSION, IMPL_VERSION, injectionMethod);
        Logger.LOGGER.info("Using java version: " + System.getProperty("java.vm.name") + " " + System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ") on " + System.getProperty("os.name"));
        Logger.LOGGER.info("Available memory (bytes): " + Runtime.getRuntime().maxMemory());
        Logger.LOGGER.info("Working directory: " + CWD.getAbsolutePath());
        if (!failedCwds.isEmpty()) {
            Logger.LOGGER.warn("Failed to use the following directories as working directory:");
            for (File failedCwd : failedCwds) {
                Logger.LOGGER.warn("\t- " + failedCwd.getAbsolutePath());
            }
        }
        if (System.getProperty("ignoreSystemRequirements") == null) {
            SystemRequirementsCheck.run(useUI);
        }

        final SplashScreen splashScreen;
        final Consumer<String> progressConsumer;
        if (useUI) {
            final float progressStep = 1F / 7F;
            foregroundWindow = splashScreen = new SplashScreen();
            progressConsumer = (text) -> {
                splashScreen.setProgress(splashScreen.getProgress() + progressStep);
                splashScreen.setText(text);
            };
            Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
                FRMProxyWindow.showException(e);
                System.exit(1);
            });
        } else {
            splashScreen = null;
            progressConsumer = text -> {
            };
        }
        progressConsumer.accept("Starting FRM Proxy");

        ConsoleHandler.hookConsole();
        FRMProxy.loadNetty();
        ClassLoaderPriorityUtil.loadOverridingJars();

        progressConsumer.accept("Loading Plugins");
        PLUGIN_MANAGER = new PluginManager();
        progressConsumer.accept("Loading Protocol Translators");
        ProtocolTranslator.init();
        progressConsumer.accept("Loading Saves");
        SAVE_MANAGER = new SaveManager();
        progressConsumer.accept("Loading Config");
        final File frmProxyConfigFile;
        if (useConfig) {
            final File absoluteConfigFile = new File(args[1]);
            if (absoluteConfigFile.isAbsolute()) {
                frmProxyConfigFile = absoluteConfigFile;
            } else {
                frmProxyConfigFile = new File(FRMProxy.getCwd(), args[1]);
            }
        } else {
            frmProxyConfigFile = new File(FRMProxy.getCwd(), "frmproxy.yml");
        }
        final boolean firstStart = !frmProxyConfigFile.exists();
        CONFIG = FRMProxyConfig.create(frmProxyConfigFile);

        if (useUI) {
            progressConsumer.accept("Loading GUI");
            splashScreen.setProgress(1f);
            splashScreen.setText("Ready");
            splashScreen.awaitEnter();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    FRMProxyWindow tmp = new FRMProxyWindow();
                    tmp.setVisible(false);
                    // reuse SAME window (splash) - no new window popup
                    splashScreen.getContentPane().removeAll();
                    splashScreen.setContentPane(tmp.contentPane);
                    splashScreen.setTitle(tmp.getTitle());
                    // keep FRMProxyWindow's logic but UI lives in splash frame
                    frmProxyWindow = tmp;
                    foregroundWindow = splashScreen;
                    splashScreen.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                    splashScreen.addWindowListener(new java.awt.event.WindowAdapter(){
                        public void windowClosing(java.awt.event.WindowEvent e){
                            tmp.eventManager.call(new com.le1tny.frmproxy.ui.events.UICloseEvent());
                            FRMProxy.getConfig().save(); FRMProxy.getSaveManager().save();
                        }
                    });
                    // transfer tabs registration to splash frame already done via tmp
                    splashScreen.revalidate();
                    splashScreen.repaint();
                    // dispose hidden tmp frame (its content now in splash)
                    tmp.dispose();
                    progressConsumer.accept("Done");
                } catch (Throwable e) {
                    Logger.LOGGER.fatal("Failed to initialize UI", e);
                    System.exit(1);
                }
            });
            if (System.getProperty("skipUpdateCheck") == null) {
                CompletableFuture.runAsync(new UpdateCheckTask(true));
            }
            EVENT_MANAGER.call(new FRMProxyLoadedEvent());
            Logger.LOGGER.info("FRM Proxy started successfully!");
        } else {
            if (useCLI) {
                final String[] cliArgs = new String[args.length - 1];
                System.arraycopy(args, 1, cliArgs, 0, cliArgs.length);
                try {
                    CONFIG.loadFromArguments(cliArgs);
                } catch (Throwable e) {
                    throw new RuntimeException("Failed to load CLI arguments", e);
                }
            } else if (firstStart) {
                Logger.LOGGER.info("This is the first start of FRMProxy. Please configure the settings in the " + frmProxyConfigFile.getName() + " file and restart FRMProxy.");
                System.exit(0);
            }

            if (System.getProperty("skipUpdateCheck") == null) {
                CompletableFuture.runAsync(new UpdateCheckTask(false));
            }
            EVENT_MANAGER.call(new FRMProxyLoadedEvent());
            Logger.LOGGER.info("FRM Proxy started successfully!");
            FRMProxy.startProxy();

            Thread.sleep(Integer.MAX_VALUE);
        }
    }

    public static void startProxy() {
        if (currentProxyServer != null) {
            throw new IllegalStateException("Proxy is already running");
        }
        try {
            Logger.LOGGER.info("Starting proxy server");
            currentProxyServer = new NetServer(new Client2ProxyChannelInitializer(() -> EVENT_MANAGER.call(new Client2ProxyHandlerCreationEvent(new Client2ProxyHandler(), false)).getHandler()));
            EVENT_MANAGER.call(new ProxyStartEvent());
            Logger.LOGGER.info("Binding proxy server to " + AddressUtil.toString(CONFIG.getBindAddress()));
            currentProxyServer.bind(CONFIG.getBindAddress(), false);
        } catch (Throwable e) {
            currentProxyServer = null;
            throw e;
        }
    }

    public static void stopProxy() {
        if (currentProxyServer != null) {
            Logger.LOGGER.info("Stopping proxy server");
            EVENT_MANAGER.call(new ProxyStopEvent());

            currentProxyServer.getChannel().close();
            currentProxyServer = null;

            for (Channel channel : CLIENT_CHANNELS) {
                try {
                    ProxyConnection.fromChannel(channel).kickClient("§cFRMProxy has been stopped");
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static void loadNetty() {
        ResourceLeakDetector.setLevel(ResourceLeakDetector.Level.DISABLED);
        if (System.getProperty("io.netty.allocator.type") == null) {
            System.setProperty("io.netty.allocator.type", PlatformDependent.isAndroid() ? "unpooled" : "pooled");
        }
        MCPipeline.useOptimizedPipeline();
        CLIENT_CHANNELS = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);
    }

    public static File getCwd() {
        return CWD;
    }

    public static PluginManager getPluginManager() {
        return PLUGIN_MANAGER;
    }

    public static SaveManager getSaveManager() {
        return SAVE_MANAGER;
    }

    public static FRMProxyConfig getConfig() {
        return CONFIG;
    }

    public static ChannelGroup getConnectedClients() {
        return CLIENT_CHANNELS;
    }

    public static NetServer getCurrentProxyServer() {
        return currentProxyServer;
    }

    public static FRMProxyWindow getFRMProxyWindow() {
        return frmProxyWindow;
    }

    public static JFrame getForegroundWindow() {
        return foregroundWindow;
    }

}
