package dev.lrxh.neptune.feature.party.menu;

import dev.lrxh.neptune.API;
import dev.lrxh.neptune.configs.impl.MenusLocale;
import dev.lrxh.neptune.feature.party.Party;
import dev.lrxh.neptune.feature.party.impl.EventType;
import dev.lrxh.neptune.feature.party.menu.buttons.events.PartyFightButton;
import dev.lrxh.neptune.utils.menu.Button;
import dev.lrxh.neptune.utils.menu.Filter;
import dev.lrxh.neptune.utils.menu.Menu;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class PartyEventMenu extends Menu {

    public PartyEventMenu() {
        super(MenusLocale.PARTY_EVENTS_TITLE.getString(), MenusLocale.PARTY_EVENTS_SIZE.getInt(), Filter.valueOf(MenusLocale.PARTY_EVENTS_FILTER.getString()));
    }

    @Override
    public List<Button> getButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        Party party = API.getProfile(player).getGameData().getParty();
        
        if (party == null) return buttons;

        for (EventType eventType : EventType.values()) {
            buttons.add(new PartyFightButton(eventType.getSlot(), party, eventType));
        }

        return buttons;
    }
}
