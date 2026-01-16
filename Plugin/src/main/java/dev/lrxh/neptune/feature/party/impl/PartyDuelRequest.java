package dev.lrxh.neptune.feature.party.impl;

import java.util.UUID;

import dev.lrxh.neptune.feature.party.Party;
import dev.lrxh.neptune.game.arena.VirtualArena;
import dev.lrxh.neptune.game.kit.Kit;
import dev.lrxh.neptune.providers.request.Request;
import lombok.Getter;

@Getter
public class PartyDuelRequest extends Request {
    private final Party senderParty;
    private final Party targetParty;
    private final Kit kit;
    private final VirtualArena arena;

    public PartyDuelRequest(UUID sender, Party senderParty, Party targetParty, Kit kit, VirtualArena arena) {
        super(sender);
        this.senderParty = senderParty;
        this.targetParty = targetParty;
        this.kit = kit;
        this.arena = arena;
    }
}
