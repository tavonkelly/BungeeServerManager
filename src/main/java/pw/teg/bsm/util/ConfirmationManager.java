package pw.teg.bsm.util;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.config.ServerInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Manages confirmation prompts for destructive actions
 */
public class ConfirmationManager {

    private static final Map<UUID, PendingAction> pendingActions = new ConcurrentHashMap<>();
    private static final long CONFIRMATION_TIMEOUT_MS = TimeUnit.SECONDS.toMillis(30);

    /**
     * Represents a pending action awaiting confirmation
     */
    public static class PendingAction {
        private final ActionType type;
        private final String serverName;
        private final long createdAt;
        private final String confirmCommand;

        public PendingAction(ActionType type, String serverName, String confirmCommand) {
            this.type = type;
            this.serverName = serverName;
            this.createdAt = System.currentTimeMillis();
            this.confirmCommand = confirmCommand;
        }

        public ActionType getType() {
            return type;
        }

        public String getServerName() {
            return serverName;
        }

        public long getCreatedAt() {
            return createdAt;
        }

        public String getConfirmCommand() {
            return confirmCommand;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() - createdAt > CONFIRMATION_TIMEOUT_MS;
        }
    }

    public enum ActionType {
        REMOVE_SERVER("remove"),
        RENAME_SERVER("rename");

        private final String displayName;

        ActionType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * Create a pending action and send confirmation prompt
     */
    public static void requestConfirmation(CommandSender sender, ServerInfo serverInfo, ActionType actionType, String confirmCommand) {
        UUID senderId = getSenderId(sender);
        
        // Check for existing pending action
        PendingAction existing = pendingActions.get(senderId);
        if (existing != null && !existing.isExpired()) {
            sender.sendMessage(TextComponent.fromLegacyText(
                    ChatColor.GRAY + "[" + ChatColor.GREEN + "ServerManager" + ChatColor.GRAY + "] " +
                    ChatColor.RED + "You have a pending action. Run '/svm confirm' to proceed or '/svm cancel' to cancel."));
            return;
        }

        // Create new pending action
        PendingAction action = new PendingAction(actionType, serverInfo.getName(), confirmCommand);
        pendingActions.put(senderId, action);

        // Send confirmation message
        String prefix = ChatColor.GRAY + "[" + ChatColor.GREEN + "ServerManager" + ChatColor.GRAY + "] ";
        int playerCount = serverInfo.getPlayers().size();
        
        sender.sendMessage(TextComponent.fromLegacyText(prefix + ChatColor.YELLOW + "⚠ Warning: " + ChatColor.GRAY + actionType.getDisplayName() + " action pending."));
        
        if (actionType == ActionType.REMOVE_SERVER && playerCount > 0) {
            sender.sendMessage(TextComponent.fromLegacyText(prefix + ChatColor.RED + "This server has " + playerCount + " player(s) online who will be kicked to the fallback server!"));
        }
        
        sender.sendMessage(TextComponent.fromLegacyText(prefix + "Type " + ChatColor.GREEN + "/svm confirm" + ChatColor.GRAY + " within 30 seconds to proceed."));
        sender.sendMessage(TextComponent.fromLegacyText(prefix + "Type " + ChatColor.RED + "/svm cancel" + ChatColor.GRAY + " to abort."));
        
        // Add clickable buttons
        sender.sendMessage(new ComponentBuilder(prefix)
                .append(ChatColor.GREEN + "[CONFIRM]")
                .event(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/svm confirm"))
                .event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                        TextComponent.fromLegacyText(ChatColor.GREEN + "Click to confirm " + actionType.getDisplayName())))
                .append(ChatColor.GRAY + "  ")
                .append(ChatColor.RED + "[CANCEL]")
                .event(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/svm cancel"))
                .event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                        TextComponent.fromLegacyText(ChatColor.RED + "Click to cancel")))
                .create());
    }

    /**
     * Check if sender has a pending action
     */
    public static PendingAction getPendingAction(CommandSender sender) {
        UUID senderId = getSenderId(sender);
        PendingAction action = pendingActions.get(senderId);
        
        if (action != null && action.isExpired()) {
            pendingActions.remove(senderId);
            sender.sendMessage(TextComponent.fromLegacyText(
                    ChatColor.GRAY + "[" + ChatColor.GREEN + "ServerManager" + ChatColor.GRAY + "] " +
                    ChatColor.RED + "Confirmation timed out. Please try again."));
            return null;
        }
        
        return action;
    }

    /**
     * Confirm and remove the pending action
     */
    public static PendingAction confirm(CommandSender sender) {
        UUID senderId = getSenderId(sender);
        return pendingActions.remove(senderId);
    }

    /**
     * Cancel the pending action
     */
    public static void cancel(CommandSender sender) {
        UUID senderId = getSenderId(sender);
        PendingAction action = pendingActions.remove(senderId);
        
        if (action == null) {
            sender.sendMessage(TextComponent.fromLegacyText(
                    ChatColor.GRAY + "[" + ChatColor.GREEN + "ServerManager" + ChatColor.GRAY + "] " +
                    ChatColor.RED + "No pending action to cancel."));
        } else {
            sender.sendMessage(TextComponent.fromLegacyText(
                    ChatColor.GRAY + "[" + ChatColor.GREEN + "ServerManager" + ChatColor.GRAY + "] " +
                    ChatColor.YELLOW + action.getType().getDisplayName() + " action cancelled."));
        }
    }

    private static UUID getSenderId(CommandSender sender) {
        // Use a combination of sender name and connection info for UUID
        return UUID.nameUUIDFromBytes(sender.getName().getBytes());
    }

    /**
     * Clear expired pending actions (call periodically)
     */
    public static void cleanupExpired() {
        pendingActions.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }
}
