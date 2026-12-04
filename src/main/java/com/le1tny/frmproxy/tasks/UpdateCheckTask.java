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
package com.le1tny.frmproxy.tasks;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vdurmont.semver4j.Semver;
import com.le1tny.frmproxy.FRMProxy;
import com.le1tny.frmproxy.ui.I18n;
import com.le1tny.frmproxy.ui.FRMProxyWindow;
import com.le1tny.frmproxy.ui.popups.DownloadPopup;
import com.le1tny.frmproxy.util.JarUtil;
import com.le1tny.frmproxy.util.logging.Logger;

import javax.swing.*;
import java.io.File;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import static com.le1tny.frmproxy.FRMProxy.VERSION;

public class UpdateCheckTask implements Runnable {

    private final boolean hasUI;

    public UpdateCheckTask(final boolean hasUI) {
        this.hasUI = hasUI;
    }

    @Override
    @SuppressWarnings("UnreachableCode")
    public void run() {
        if (VERSION.startsWith("$")) return; // Dev env check
        try {
            URL url = new URL("https://api.github.com/repos/Le1tnyFRM/FRM-Proxy/releases/latest");
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("GET");
            con.setRequestProperty("User-Agent", "FRM-Proxy/" + VERSION);
            con.setConnectTimeout(5000);
            con.setReadTimeout(5000);

            InputStream in = con.getInputStream();
            byte[] bytes = new byte[1024];
            int read;
            StringBuilder builder = new StringBuilder();
            while ((read = in.read(bytes)) != -1) builder.append(new String(bytes, 0, read));
            con.disconnect();

            JsonObject object = JsonParser.parseString(builder.toString()).getAsJsonObject();
            String latestVersion = object.get("tag_name").getAsString().substring(1);
            boolean updateAvailable;
            try {
                Semver versionSemver = new Semver(VERSION);
                Semver latestVersionSemver = new Semver(latestVersion);
                updateAvailable = latestVersionSemver.isGreaterThan(versionSemver);
                if (versionSemver.isGreaterThan(latestVersionSemver)) Logger.LOGGER.warn("You are running a dev version of FRMProxy");
            } catch (Throwable t) {
                updateAvailable = !VERSION.equals(latestVersion);
            }
            if (updateAvailable) {
                Logger.LOGGER.warn("You are running an outdated version of FRM Proxy! Latest version: " + latestVersion);
                if (this.hasUI) {
                    SwingUtilities.invokeLater(() -> {
                        int chosen = JOptionPane.showConfirmDialog(
                            FRMProxy.getForegroundWindow(),
                            "You are running an outdated version of FRM Proxy! Current: " + VERSION + ", Latest: " + latestVersion + "\n\nDo you want to download the new version?",
                            "FRM Proxy Update",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE
                        );
                        if (chosen == JOptionPane.YES_OPTION) {
                            FRMProxyWindow.openURL("https://github.com/Le1tnyFRM/FRM-Proxy/releases/new");
                        }
                    });
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void showUpdateWarning(final String latestVersion) {
        JOptionPane.showMessageDialog(FRMProxy.getForegroundWindow(), I18n.get("popup.update.info", VERSION, latestVersion), "FRMProxy", JOptionPane.WARNING_MESSAGE);
    }

    private void showUpdateQuestion(final String name, final String downloadUrl, final String latestVersion) {
        int chosen = JOptionPane.showConfirmDialog(FRMProxy.getForegroundWindow(), I18n.get("popup.update.info", VERSION, latestVersion) + "\n\n" + I18n.get("popup.update.question"), "FRMProxy", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (chosen == JOptionPane.YES_OPTION) {
            final File f = new File(JarUtil.getJarFile().map(File::getParentFile).orElseThrow(), name);
            new DownloadPopup(FRMProxy.getForegroundWindow(), downloadUrl, f, () -> SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(FRMProxy.getForegroundWindow(), I18n.get("popup.update.success"), "FRMProxy", JOptionPane.INFORMATION_MESSAGE);
                try {
                    JarUtil.launch(f);
                    System.exit(0);
                } catch (Throwable e) {
                    Logger.LOGGER.error("Could not start the new FRMProxy jar", e);
                    FRMProxyWindow.showException(e);
                }
            }), t -> {
                if (t != null) {
                    Logger.LOGGER.error("Could not download the latest version of FRMProxy", t);
                    FRMProxyWindow.showException(t);
                }
            });
        }
    }

    private boolean isMainFRMProxyJar(final JsonObject root, final JsonObject assetObject) {
        return assetObject.get("name").getAsString().equals(root.get("name").getAsString() + ".jar");
    }

    private boolean isJava8FRMProxyJar(final JsonObject root, final JsonObject assetObject) {
        return assetObject.get("name").getAsString().equals(root.get("name").getAsString() + "+java8.jar");
    }

}
