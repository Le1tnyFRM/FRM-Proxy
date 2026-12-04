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
import com.le1tny.frmproxy.FRMProxy;
import com.le1tny.frmproxy.protocoltranslator.frmproxy.FRMProxyConfig;
import com.le1tny.frmproxy.saves.impl.accounts.Account;

import java.util.List;

public class AccountTypeSerializer extends ConfigTypeSerializer<FRMProxyConfig, Account> {

    public AccountTypeSerializer(final FRMProxyConfig config) {
        super(config);
    }

    @Override
    public Account deserialize(final Class<Account> typeClass, final Object serializedObject) {
        final List<Account> accounts = FRMProxy.getSaveManager().accountsSave.getAccounts();
        final int accountIndex = (int) serializedObject;
        if (this.config.getAuthMethod() == FRMProxyConfig.AuthMethod.ACCOUNT && accountIndex >= 0 && accountIndex < accounts.size()) {
            return accounts.get(accountIndex);
        } else {
            return null;
        }
    }

    @Override
    public Object serialize(final Account object) {
        if (object != null) {
            return FRMProxy.getSaveManager().accountsSave.getAccounts().indexOf(object);
        } else {
            return 0;
        }
    }

}
