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

import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import net.lenni0451.optconfig.serializer.ConfigTypeSerializer;
import com.le1tny.frmproxy.protocoltranslator.frmproxy.FRMProxyConfig;

public class ProtocolVersionTypeSerializer extends ConfigTypeSerializer<FRMProxyConfig, ProtocolVersion> {

    public ProtocolVersionTypeSerializer(final FRMProxyConfig config) {
        super(config);
    }

    @Override
    public ProtocolVersion deserialize(final Class<ProtocolVersion> typeClass, final Object serializedObject) {
        return ProtocolVersion.getClosest((String) serializedObject);
    }

    @Override
    public Object serialize(final ProtocolVersion object) {
        return object.getName();
    }

}
