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
package com.le1tny.frmproxy.protocoltranslator.providers;

import com.viaversion.viabackwards.protocol.v1_20_5to1_20_3.provider.TransferProvider;
import com.viaversion.viabackwards.protocol.v1_20_5to1_20_3.storage.CookieStorage;
import com.viaversion.viaversion.api.connection.UserConnection;
import io.netty.channel.Channel;
import net.raphimc.netminecraft.util.MinecraftServerAddress;
import com.le1tny.frmproxy.proxy.session.ProxyConnection;
import com.le1tny.frmproxy.proxy.util.CloseAndReturn;
import com.le1tny.frmproxy.proxy.util.TransferDataHolder;

import java.net.InetSocketAddress;

public class FRMProxyTransferProvider implements TransferProvider {

    @Override
    public void connectToServer(UserConnection user, String host, int port) {
        final InetSocketAddress newAddress = MinecraftServerAddress.ofResolved(host, port);
        final Channel channel = ProxyConnection.fromChannel(user.getChannel()).getC2P();
        TransferDataHolder.addTempRedirect(channel, newAddress);
        if (user.has(CookieStorage.class)) {
            TransferDataHolder.addCookieStorage(channel, user.get(CookieStorage.class));
        }
        try {
            ProxyConnection.fromUserConnection(user).kickClient("§aThe server transferred you to another server §7(§e" + newAddress.getHostName() + ":" + newAddress.getPort() + "§7)§a. Please reconnect to FRMProxy.");
        } catch (CloseAndReturn ignored) {
        }
    }

}
