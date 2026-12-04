package com.le1tny.frmproxy.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.extras.FlatInspector;
import com.formdev.flatlaf.extras.FlatUIDefaultsInspector;
import net.lenni0451.lambdaevents.LambdaManager;
import net.lenni0451.lambdaevents.generator.LambdaMetaFactoryGenerator;
import net.lenni0451.reflect.JavaBypass;
import net.lenni0451.reflect.stream.RStream;
import com.le1tny.frmproxy.FRMProxy;
import com.le1tny.frmproxy.ui.events.UICloseEvent;
import com.le1tny.frmproxy.ui.impl.*;
import com.le1tny.frmproxy.util.logging.Logger;
import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public class FRMProxyWindow extends JFrame {
    public final LambdaManager eventManager = LambdaManager.threadSafe(new LambdaMetaFactoryGenerator(JavaBypass.TRUSTED_LOOKUP));
    public static final int BORDER_PADDING = 14;
    public static final int BODY_BLOCK_PADDING = 12;
    public final JTabbedPane contentPane = new JTabbedPane();
    private final List<UITab> tabs = new ArrayList<>();
    public final GeneralTab generalTab = new GeneralTab(this);
    public final AdvancedTab advancedTab = new AdvancedTab(this);
    public final AccountsTab accountsTab = new AccountsTab(this);
    public final UISettingsTab uiSettingsTab = new UISettingsTab(this);
    public FRMProxyWindow() {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> showException(e));
        this.eventManager.register(this);
        this.setLookAndFeel();
        this.initWindow();
        this.initTabs();
        FlatInspector.install("ctrl shift I");
        FlatUIDefaultsInspector.install("ctrl shift O");
        ToolTipManager.sharedInstance().setInitialDelay(100);
        ToolTipManager.sharedInstance().setDismissDelay(10_000);
        SwingUtilities.updateComponentTreeUI(this);
        this.setVisible(true);
    }
    private void setLookAndFeel() {
        try {
            FlatDarkLaf.setup();
            Color bg=new Color(48,48,48);
            Color tabBg=new Color(48,48,48);
            UIManager.put("Panel.background", bg);
            UIManager.getLookAndFeelDefaults().put("Panel.background", bg);
            UIManager.put("TabbedPane.background", bg);
            UIManager.getLookAndFeelDefaults().put("TabbedPane.background", bg);
            UIManager.put("TabbedPane.contentAreaColor", bg);
            UIManager.getLookAndFeelDefaults().put("TabbedPane.contentAreaColor", bg);
            UIManager.put("TabbedPane.tabAreaBackground", bg);
            UIManager.getLookAndFeelDefaults().put("TabbedPane.tabAreaBackground", bg);
            UIManager.put("TabbedPane.underlineColor", new Color(255,215,0));
            UIManager.put("TabbedPane.hoverColor", new Color(64,64,64));
            UIManager.put("TabbedPane.selectedBackground", tabBg);
            UIManager.getLookAndFeelDefaults().put("TabbedPane.selectedBackground", tabBg);
            UIManager.put("TabbedPane.focusColor", new Color(255,215,0));
            UIManager.put("TabbedPane.inactiveUnderlineColor", new Color(90,90,90));
            UIManager.put("Frame.background", bg);
            UIManager.put("RootPane.background", bg);
            UIManager.put("Viewport.background", bg);
            UIManager.put("ScrollPane.background", bg);
            UIManager.put("TextComponent.arc", 14);
            UIManager.put("Button.arc", 14);
            UIManager.put("Component.arc", 14);
            UIManager.put("TabbedPane.tabHeight", 34);
            UIManager.put("TabbedPane.tabInsets", new Insets(6,16,6,16));
            UIManager.put("TabbedPane.showTabSeparators", true);
            UIManager.put("Component.focusWidth", 1);
            UIManager.put("TabbedPane.tabsOverlapBorder", true);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("Component.accentColor", new Color(255,215,0));
        } catch (Throwable t) { t.printStackTrace(); }
    }
    private void initWindow() {
        this.setTitle("FRM Proxy v" + FRMProxy.VERSION);
        this.setUndecorated(true);
        this.setBackground(new Color(48, 48, 48));
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                FRMProxyWindow.this.eventManager.call(new UICloseEvent());
                FRMProxy.getConfig().save();
                FRMProxy.getSaveManager().save();
            }
        });
        this.setSize(620, 460);
        this.setMinimumSize(new Dimension(560, 420));
        this.setLocationRelativeTo(null);
        this.contentPane.setFont(this.contentPane.getFont().deriveFont(Font.BOLD, 12f));
        this.contentPane.setBackground(new Color(48,48,48));
        this.contentPane.setOpaque(true);
        JPanel trailing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        trailing.setOpaque(false);
        JButton min = createTitleBarButton(0, e -> getHostFrame().setState(JFrame.ICONIFIED));
        JButton max = createTitleBarButton(1, e -> {
            JFrame host = getHostFrame();
            if ((host.getExtendedState() & JFrame.MAXIMIZED_BOTH) == 0) host.setExtendedState(JFrame.MAXIMIZED_BOTH);
            else host.setExtendedState(JFrame.NORMAL);
        });
        JButton close = createTitleBarButton(2, e -> {
            JFrame host = getHostFrame();
            host.dispatchEvent(new WindowEvent(host, WindowEvent.WINDOW_CLOSING));
        });
        trailing.add(min);
        trailing.add(max);
        trailing.add(close);
        this.contentPane.putClientProperty("JTabbedPane.trailingComponent", trailing);
        this.setContentPane(this.contentPane);
        this.getRootPane().setBorder(BorderFactory.createLineBorder(new Color(60, 60, 60), 1));
        installWindowDragSupport();
    }

    private JFrame getHostFrame() {
        Window w = SwingUtilities.getWindowAncestor(this.contentPane);
        return (w instanceof JFrame jf) ? jf : this;
    }

    private JButton createTitleBarButton(final int type, final java.awt.event.ActionListener action) {
        final JButton btn = new JButton() {
            private boolean hovered = false;
            {
                addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override public void mouseEntered(java.awt.event.MouseEvent e) { hovered = true; repaint(); }
                    @Override public void mouseExited(java.awt.event.MouseEvent e) { hovered = false; repaint(); }
                });
            }
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                if (hovered) {
                    g2.setColor(type == 2 ? new Color(232, 17, 35) : new Color(255, 255, 255, 28));
                    g2.fillRoundRect(2, 3, w - 4, h - 6, 8, 8);
                }
                g2.setColor(hovered ? Color.WHITE : new Color(210, 210, 210));
                int cx = w / 2, cy = h / 2;
                if (type == 0) {
                    g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(cx - 5, cy + 1, cx + 5, cy + 1);
                } else if (type == 1) {
                    g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
                    if ((getHostFrame().getExtendedState() & JFrame.MAXIMIZED_BOTH) != 0) {
                        g2.drawRect(cx - 3, cy - 5, 7, 7);
                        g2.drawLine(cx - 5, cy - 3, cx - 5, cy + 4);
                        g2.drawLine(cx - 5, cy + 4, cx + 2, cy + 4);
                    } else {
                        g2.drawRect(cx - 4, cy - 4, 8, 8);
                    }
                } else {
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(cx - 4, cy - 4, cx + 4, cy + 4);
                    g2.drawLine(cx + 4, cy - 4, cx - 4, cy + 4);
                }
                g2.dispose();
            }
        };
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setBorder(BorderFactory.createEmptyBorder());
        btn.setPreferredSize(new Dimension(40, 34));
        btn.addActionListener(action);
        return btn;
    }

    private void installWindowDragSupport() {
        final Point[] dragStartScreen = new Point[1];
        final Point[] windowStart = new Point[1];
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (!(event instanceof java.awt.event.MouseEvent me)) return;
            Component comp = me.getComponent();
            Window host = SwingUtilities.getWindowAncestor(this.contentPane);
            if (comp == null || host == null || SwingUtilities.getWindowAncestor(comp) != host) return;
            int id = me.getID();
            if (id == java.awt.event.MouseEvent.MOUSE_PRESSED && SwingUtilities.isLeftMouseButton(me)) {
                if (comp instanceof AbstractButton) return;
                Point pt = SwingUtilities.convertPoint(comp, me.getPoint(), host);
                if (pt.y >= 0 && pt.y <= 34) {
                    dragStartScreen[0] = me.getLocationOnScreen();
                    windowStart[0] = host.getLocation();
                }
            } else if (id == java.awt.event.MouseEvent.MOUSE_DRAGGED) {
                if (dragStartScreen[0] != null && windowStart[0] != null) {
                    if (host instanceof JFrame jf && (jf.getExtendedState() & JFrame.MAXIMIZED_BOTH) != 0) {
                        jf.setExtendedState(JFrame.NORMAL);
                        windowStart[0] = host.getLocation();
                        dragStartScreen[0] = me.getLocationOnScreen();
                        return;
                    }
                    Point now = me.getLocationOnScreen();
                    host.setLocation(windowStart[0].x + (now.x - dragStartScreen[0].x), windowStart[0].y + (now.y - dragStartScreen[0].y));
                }
            } else if (id == java.awt.event.MouseEvent.MOUSE_RELEASED) {
                dragStartScreen[0] = null;
                windowStart[0] = null;
            }
        }, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
    }
    private void initTabs() {
        RStream.of(this).fields().filter(field -> UITab.class.isAssignableFrom(field.type())).forEach(field -> {
            final UITab tab = field.get();
            this.tabs.add(field.get());
            tab.add(this.contentPane);
            this.eventManager.register(tab);
        });
        this.contentPane.addChangeListener(e -> {
            int idx = contentPane.getSelectedIndex();
            if (idx >= 0 && idx < FRMProxyWindow.this.tabs.size()) FRMProxyWindow.this.tabs.get(idx).onTabOpened();
        });
    }
    public static void openURL(final String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) Desktop.getDesktop().browse(new URI(url));
            else new ProcessBuilder("xdg-open", url).start();
        } catch (Throwable t) { showInfo(I18n.get("generic.could_not_open_url", url)); }
    }
    public static void showException(final Throwable t) {
        Logger.LOGGER.error("Caught exception in thread " + Thread.currentThread().getName(), t);
        StringBuilder b = new StringBuilder("An error occurred:\n");
        b.append("[").append(t.getClass().getSimpleName()).append("] ").append(t.getMessage()).append("\n");
        for (StackTraceElement e : t.getStackTrace()) b.append(e.toString()).append("\n");
        showError(b.toString());
    }
    public static void showInfo(final String m){ showNotification(m, JOptionPane.INFORMATION_MESSAGE); }
    public static void showWarning(final String m){ showNotification(m, JOptionPane.WARNING_MESSAGE); }
    public static void showError(final String m){ showNotification(m, JOptionPane.ERROR_MESSAGE); }
    public static void showNotification(final String message, final int type){ JOptionPane.showMessageDialog(FRMProxy.getForegroundWindow(), message, "FRM Proxy", type); }
}
