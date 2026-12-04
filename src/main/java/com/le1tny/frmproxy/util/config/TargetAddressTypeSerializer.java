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
package com.le1tny.frmproxy.util.config;

import net.lenni0451.optconfig.serializer.ConfigTypeSerializer;
import com.le1tny.frmproxy.protocoltranslator.frmproxy.FRMProxyConfig;
import com.le1tny.frmproxy.util.AddressUtil;

import java.net.SocketAddress;

public class TargetAddressTypeSerializer extends ConfigTypeSerializer<FRMProxyConfig, SocketAddress> {

    public TargetAddressTypeSerializer(final FRMProxyConfig config) {
        super(config);
    }

    @Override
    public SocketAddress deserialize(final Class<SocketAddress> typeClass, final Object serializedObject) {
        return AddressUtil.parse((String) serializedObject, this.config.getTargetVersion());
    }

    @Override
    public Object serialize(final SocketAddress object) {
        return AddressUtil.toString(object);
    }

}
