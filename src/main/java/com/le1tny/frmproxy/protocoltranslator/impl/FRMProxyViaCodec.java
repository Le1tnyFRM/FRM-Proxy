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
package com.le1tny.frmproxy.protocoltranslator.impl;

import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.platform.ViaCodecHandler;
import io.netty.channel.ChannelHandlerContext;
import com.le1tny.frmproxy.FRMProxy;
import com.le1tny.frmproxy.util.logging.Logger;

public class FRMProxyViaCodec extends ViaCodecHandler {

    public FRMProxyViaCodec(UserConnection user) {
        super(user);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (FRMProxy.getConfig().shouldIgnoreProtocolTranslationErrors()) {
            try {
                super.channelRead(ctx, msg);
            } catch (Throwable e) {
                Logger.LOGGER.error("ProtocolTranslator packet translation error occurred", e);
            }
        } else {
            super.channelRead(ctx, msg);
        }
    }

}
