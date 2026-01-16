package dev.lrxh.neptune.feature.party;

import dev.lrxh.neptune.API;
import dev.lrxh.neptune.Neptune;
import dev.lrxh.neptune.configs.impl.MessagesLocale;
import dev.lrxh.neptune.feature.party.impl.PartyDuelRequest;
import dev.lrxh.neptune.feature.party.impl.PartyRequest;
import dev.lrxh.neptune.game.arena.VirtualArena;
import dev.lrxh.neptune.game.kit.Kit;
import dev.lrxh.neptune.game.match.MatchService;
import dev.lrxh.neptune.game.match.impl.participant.Participant;
import dev.lrxh.neptune.game.match.impl.team.MatchTeam;
import dev.lrxh.neptune.profile.ProfileService;
import dev.lrxh.neptune.profile.data.ProfileState;
import dev.lrxh.neptune.profile.impl.Profile;
import dev.lrxh.neptune.providers.clickable.ClickableComponent;
import dev.lrxh.neptune.providers.clickable.Replacement;
import dev.lrxh.neptune.utils.CC;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@Getter
@Setter
public class Party {
    private final HashSet<UUID> users;
    private final Neptune plugin;
    private UUID leader;
    private boolean open;
    private int maxUsers;
    private boolean duelRequests;

    public Party(UUID leader, int max, Neptune plugin) {
        this.leader = leader;
        this.users = new HashSet<>();
        this.users.add(leader);
        this.open = false;
        this.maxUsers = max;
        this.duelRequests = true;
        this.plugin = plugin;

        setupPlayer(leader);
    }

    public String getLeaderName() {
        Player player = Bukkit.getPlayer(leader);
        if (player == null) {
            users.remove(leader);
            return "";
        }

        return player.getName();
    }

    public boolean isLeader(UUID playerUUID) {
        return leader.equals(playerUUID);
    }

    public void invite(UUID playerUUID) {
        Player player = Bukkit.getPlayer(playerUUID);
        if (player == null)
            return;

        TextComponent accept = new ClickableComponent(
                MessagesLocale.PARTY_ACCEPT.getString().replace("<leader>", getLeaderName()),
                "/party accept " + leader, MessagesLocale.PARTY_ACCEPT_HOVER.getString()).build();

        MessagesLocale.PARTY_INVITATION.send(playerUUID,
                new Replacement("<accept>", accept),
                new Replacement("<leader>", getLeaderName()));

        Profile profile = API.getProfile(playerUUID);
        profile.getGameData().addRequest(new PartyRequest(leader, this), leader,
                ignore -> MessagesLocale.PARTY_EXPIRED.send(leader, new Replacement("<player>", player.getName())));
    }

    public void accept(UUID playerUUID) {
        if (users.size() + 1 > maxUsers) {
            Player player = Bukkit.getPlayer(playerUUID);
            if (player != null) {
                player.sendMessage(CC.color("&cThis party is full!"));
            }
            return;
        }
        setupPlayer(playerUUID);
    }

    private void setupPlayer(UUID playerUUID) {
        Player invitedPlayer = Bukkit.getPlayer(playerUUID);
        if (invitedPlayer == null)
            return;
        users.add(playerUUID);
        Profile profile = API.getProfile(playerUUID);
        profile.getGameData().setParty(this);
        profile.setState(ProfileState.IN_PARTY);
        if (!playerUUID.equals(leader)) {
            broadcast(MessagesLocale.PARTY_JOINED, new Replacement("<player>", invitedPlayer.getName()));
        }
        API.getProfile(playerUUID).getGameData().removeRequest(leader);
    }

    public void kick(UUID playerUUID) {
        Player player = Bukkit.getPlayer(playerUUID);
        String playerName = player != null ? player.getName() : "Unknown";
        broadcast(MessagesLocale.PARTY_KICK, new Replacement("<player>", playerName));
        remove(playerUUID);
    }

    public void remove(UUID playerUUID) {
        if (leader.equals(playerUUID)) {
            disband();
            return;
        }

        Profile profile = API.getProfile(playerUUID);
        users.remove(playerUUID);
        profile.setState(ProfileState.IN_LOBBY);
        profile.getGameData().setParty(null);
    }

    public void leave(UUID playerUUID) {
        Player player = Bukkit.getPlayer(playerUUID);
        String playerName = player != null ? player.getName() : "Unknown";
        
        if (leader.equals(playerUUID)) {
            disband();
            return;
        }

        Profile profile = API.getProfile(playerUUID);
        users.remove(playerUUID);
        profile.setState(ProfileState.IN_LOBBY);
        profile.getGameData().setParty(null);
        
        broadcast(MessagesLocale.PARTY_LEAVE, new Replacement("<player>", playerName));
    }

    public void disband() {
        broadcast(MessagesLocale.PARTY_DISBANDED);

        forEachMemberAsUUID(uuid -> {
            Profile profile = API.getProfile(uuid);
            profile.getGameData().setParty(null);
            if (profile.getState().equals(ProfileState.IN_PARTY))
                profile.setState(ProfileState.IN_LOBBY);
        });

        PartyService.get().removeParty(this);
    }

    public void broadcast(MessagesLocale messagesLocale, Replacement... replacements) {
        forEachMemberAsUUID(uuid -> messagesLocale.send(uuid, replacements));
    }

    public void chat(Player sender, String message) {
        String formattedMessage = MessagesLocale.PARTY_CHAT_FORMAT.getString()
                .replace("<player>", sender.getName())
                .replace("<message>", message);
        
        forEachMemberAsPlayer(player -> player.sendMessage(CC.color(formattedMessage)));
    }

    public String getUserNames() {
        StringBuilder playerNames = new StringBuilder();
        forEachMemberAsPlayer(player -> {
            if (!playerNames.isEmpty()) {
                playerNames.append(MessagesLocale.MATCH_COMMA.getString());
            }

            playerNames.append(player.getName());
        });
        return playerNames.toString();
    }

    public void forEachMemberAsPlayer(Consumer<Player> action) {
        for (UUID user : users) {
            Player player = Bukkit.getPlayer(user);
            if (player != null) {
                action.accept(player);
            }
        }
    }

    public void forEachMemberAsUUID(Consumer<UUID> action) {
        for (UUID user : users) {
            action.accept(user);
        }
    }

    public void transfer(Player player, Player target) {
        this.setLeader(target.getUniqueId());
        this.broadcast(MessagesLocale.PARTY_TRANSFER, new Replacement("<leader>", player.getName()),
                new Replacement("<target>", target.getName()));
    }

    public boolean advertise() {
        Profile leaderProfile = API.getProfile(leader);

        if (leaderProfile.hasCooldownEnded("party_advertise")) {
            leaderProfile.addCooldown("party_advertise", 300_000);

            setOpen(true);
            for (Profile profile : ProfileService.get().profiles.values()) {
                TextComponent join = new ClickableComponent(
                        MessagesLocale.PARTY_ADVERTISE_JOIN.getString(),
                        "/party join " + getLeaderName(),
                        MessagesLocale.PARTY_ADVERTISE_JOIN_HOVER.getString().replaceAll("<leader>", getLeaderName()))
                        .build();

                MessagesLocale.PARTY_ADVERTISE_MESSAGE.send(
                        profile.getPlayerUUID(),
                        new Replacement("<join>", join),
                        new Replacement("<leader>", getLeaderName()));
            }

            return true;
        }

        return false;
    }

    public void sendDuelRequest(Party targetParty, Kit kit, VirtualArena arena) {
        if (!targetParty.isDuelRequests()) {
            forEachMemberAsPlayer(p -> p.sendMessage(CC.color("&cThat party has duel requests disabled!")));
            return;
        }

        PartyDuelRequest request = new PartyDuelRequest(leader, this, targetParty, kit, arena);
        
        Profile targetLeaderProfile = API.getProfile(targetParty.getLeader());
        
        TextComponent acceptButton = new ClickableComponent(
                MessagesLocale.PARTY_DUEL_ACCEPT_BUTTON.getString(),
                "/party acceptduel " + leader,
                MessagesLocale.PARTY_DUEL_ACCEPT_HOVER.getString()).build();

        targetParty.broadcast(MessagesLocale.PARTY_DUEL_REQUEST_RECEIVED,
                new Replacement("<party>", getLeaderName()),
                new Replacement("<kit>", kit.getDisplayName()),
                new Replacement("<accept>", acceptButton));

        broadcast(MessagesLocale.PARTY_DUEL_REQUEST_SENT,
                new Replacement("<party>", targetParty.getLeaderName()),
                new Replacement("<kit>", kit.getDisplayName()));

        targetLeaderProfile.getGameData().addRequest(request, leader,
                ignore -> MessagesLocale.PARTY_DUEL_EXPIRED.send(leader, 
                        new Replacement("<party>", targetParty.getLeaderName())));
    }

    public void acceptDuelRequest(UUID senderLeaderUUID) {
        Profile leaderProfile = API.getProfile(leader);
        PartyDuelRequest request = (PartyDuelRequest) leaderProfile.getGameData().getRequests().get(senderLeaderUUID);
        
        if (request == null) {
            Player leaderPlayer = Bukkit.getPlayer(leader);
            if (leaderPlayer != null) {
                leaderPlayer.sendMessage(CC.color("&cNo pending duel request from that party!"));
            }
            return;
        }

        Party senderParty = request.getSenderParty();
        Kit kit = request.getKit();
        VirtualArena arena = request.getArena();

        if (!canStartMatch() || !senderParty.canStartMatch()) {
            broadcast(MessagesLocale.PARTY_DUEL_CANNOT_START);
            senderParty.broadcast(MessagesLocale.PARTY_DUEL_CANNOT_START);
            return;
        }

        leaderProfile.getGameData().removeRequest(senderLeaderUUID);
        
        startPartyVsPartyMatch(senderParty, kit, arena);
    }

    public boolean canStartMatch() {
        for (UUID uuid : users) {
            Profile profile = API.getProfile(uuid);
            if (profile == null) return false;
            if (!profile.getState().equals(ProfileState.IN_PARTY)) return false;
        }
        return true;
    }

    public void startPartyVsPartyMatch(Party otherParty, Kit kit, VirtualArena arena) {
        List<Participant> team1Participants = new ArrayList<>();
        List<Participant> team2Participants = new ArrayList<>();

        forEachMemberAsPlayer(player -> {
            team1Participants.add(new Participant(player));
        });

        otherParty.forEachMemberAsPlayer(player -> {
            team2Participants.add(new Participant(player));
        });

        MatchTeam team1 = new MatchTeam(team1Participants);
        MatchTeam team2 = new MatchTeam(team2Participants);

        Bukkit.getScheduler().runTask(Neptune.get(), () -> {
            MatchService.get().startMatch(team1, team2, kit, arena);
        });
    }

    public int getOnlineCount() {
        int count = 0;
        for (UUID uuid : users) {
            if (Bukkit.getPlayer(uuid) != null) {
                count++;
            }
        }
        return count;
    }
}
