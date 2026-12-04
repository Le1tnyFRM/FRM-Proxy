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
package com.le1tny.frmproxy.cli.command.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.le1tny.frmproxy.cli.command.Command;
import com.le1tny.frmproxy.cli.command.executor.CommandExecutor;

public class StopCommand extends Command {

    public StopCommand() {
        super("stop", "Stop FRMProxy", "stop", "exit", "end");
    }

    @Override
    public void register(final LiteralArgumentBuilder<CommandExecutor> builder) {
        builder.executes(context -> {
            context.getSource().sendMessage("Stopping FRMProxy...");
            System.exit(0);
            return 1;
        });
    }

}
