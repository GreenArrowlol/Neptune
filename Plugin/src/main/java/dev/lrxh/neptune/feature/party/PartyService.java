package dev.lrxh.neptune.feature.party;

import lombok.Getter;

import java.util.HashMap;
import java.util.UUID;

@Getter
public class PartyService {
    private static PartyService instance;
    private final HashMap<UUID, Party> parties = new HashMap<>();

    public static PartyService get() {
        if (instance == null) instance = new PartyService();

        return instance;
    }

    public void addParty(Party party) {
        this.parties.put(party.getLeader(), party);
    }

    public void removeParty(Party party) {
        this.parties.remove(party.getLeader());
    }

    public Party getPartyByLeader(UUID leaderUUID) {
        return parties.get(leaderUUID);
    }

    public Party getPartyByMember(UUID memberUUID) {
        for (Party party : parties.values()) {
            if (party.getUsers().contains(memberUUID)) {
                return party;
            }
        }
        return null;
    }

    public int getPartyCount() {
        return parties.size();
    }

    public int getTotalPlayersInParties() {
        int count = 0;
        for (Party party : parties.values()) {
            count += party.getOnlineCount();
        }
        return count;
    }
}
