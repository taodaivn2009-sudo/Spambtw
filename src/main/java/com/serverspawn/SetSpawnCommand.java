package com.serverspawn;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;
import net.minecraft.src.ChatMessageComponent;
import net.minecraft.src.CommandBase;
import net.minecraft.src.EntityPlayerMP;
import net.minecraft.src.EnumChatFormatting;
import net.minecraft.src.ICommand;
import net.minecraft.src.ICommandSender;
import net.minecraft.src.ServerConfigurationManager;

public class SetSpawnCommand extends CommandBase {
    private static final String USAGE_TEXT = "Usage: setspawn <ten_nguoi_choi> | setspawn <x> <y> <z>";

    @Override
    public int compareTo(Object other) {
        if (other instanceof ICommand) {
            return this.getCommandName().compareTo(((ICommand) other).getCommandName());
        }
        return 0;
    }

    @Override
    public String getCommandName() {
        return "setspawn";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return USAGE_TEXT;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            sendError(sender, "Error: Server instance is not available.");
            return;
        }

        if (args.length == 0) {
            if (!(sender instanceof EntityPlayerMP)) {
                sendInfo(sender, USAGE_TEXT);
                return;
            }
            EntityPlayerMP caller = (EntityPlayerMP) sender;
            if (!checkOverworld(sender, caller)) {
                return;
            }
            saveAndNotify(server, sender, caller.posX, caller.posY, caller.posZ, caller.rotationYaw, caller.rotationPitch, caller.getCommandSenderName());
            return;
        }

        if (args.length == 1) {
            String targetName = args[0];
            EntityPlayerMP target = findOnlinePlayer(server, targetName);
            if (target == null) {
                sendError(sender, "Error: Player '" + targetName + "' is not online.");
                return;
            }
            if (!checkOverworld(sender, target)) {
                return;
            }
            saveAndNotify(server, sender, target.posX, target.posY, target.posZ, target.rotationYaw, target.rotationPitch, target.getCommandSenderName());
            return;
        }

        if (args.length == 3) {
            Double x = parseCoord(args[0], -30000000.0, 30000000.0);
            Double y = parseCoord(args[1], 0.0, 256.0);
            Double z = parseCoord(args[2], -30000000.0, 30000000.0);
            if (x == null || y == null || z == null) {
                sendError(sender, "Error: Invalid coordinates. " + USAGE_TEXT);
                return;
            }
            saveAndNotify(server, sender, x, y, z, 0.0F, 0.0F, null);
            return;
        }

        sendInfo(sender, USAGE_TEXT);
    }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length != 1) {
            return null;
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return null;
        }
        String prefix = (args[0] == null) ? "" : args[0].toLowerCase(Locale.ROOT);
        String[] playerNames = server.getAllUsernames();
        List<String> matches = new ArrayList<>();
        if (playerNames != null) {
            for (String name : playerNames) {
                if (name != null && name.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    matches.add(name);
                }
            }
        }
        return matches;
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }

    private static EntityPlayerMP findOnlinePlayer(MinecraftServer server, String name) {
        ServerConfigurationManager configManager = server.getConfigurationManager();
        if (configManager == null || name == null || name.isEmpty()) {
            return null;
        }
        EntityPlayerMP exact = configManager.getPlayerEntity(name);
        if (exact != null) {
            return exact;
        }
        for (Object obj : configManager.playerEntityList) {
            if (obj instanceof EntityPlayerMP) {
                EntityPlayerMP candidate = (EntityPlayerMP) obj;
                if (candidate.getCommandSenderName().equalsIgnoreCase(name)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static boolean checkOverworld(ICommandSender sender, EntityPlayerMP player) {
        if (player.dimension != 0) {
            sendError(sender,
                    "Error: Cannot set server spawn because player '" + player.getCommandSenderName()
                            + "' is in " + formatDimensionName(player.dimension)
                            + " (dimension " + player.dimension + "). Player must be in the Overworld (dimension 0).");
            return false;
        }
        return true;
    }

    private static String formatDimensionName(int dimension) {
        if (dimension == -1) {
            return "the Nether";
        }
        if (dimension == 1) {
            return "The End";
        }
        if (dimension == 0) {
            return "the Overworld";
        }
        return "dimension " + dimension;
    }

    private static void saveAndNotify(
            MinecraftServer server,
            ICommandSender sender,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            String fromPlayerName
    ) {
        ServerSpawnConfig.getInstance().setSpawn(x, y, z, yaw, pitch);
        ServerSpawnHelper.syncOverworldSpawn(server, x, y, z, true);

        String sourceNote = (fromPlayerName != null) ? (" (from player " + fromPlayerName + ")") : "";
        String msg = String.format(
                Locale.ROOT,
                "[ServerSpawn] Global server spawn saved to X=%.2f, Y=%.2f, Z=%.2f (Yaw=%.1f, Pitch=%.1f)%s -> config/serverspawn.properties",
                x, y, z, yaw, pitch, sourceNote
        );

        sendSuccess(sender, msg);
        if (sender != server) {
            server.sendChatToPlayer(ChatMessageComponent.createFromText(msg));
        }
    }

    private static Double parseCoord(String raw, double min, double max) {
        try {
            double val = Double.parseDouble(raw);
            if (!Double.isFinite(val) || val < min || val > max) {
                return null;
            }
            return val;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static void sendInfo(ICommandSender sender, String text) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromText(text));
    }

    private static void sendSuccess(ICommandSender sender, String text) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromText(text).setColor(EnumChatFormatting.GREEN));
    }

    private static void sendError(ICommandSender sender, String text) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromText(text).setColor(EnumChatFormatting.RED));
    }
}
