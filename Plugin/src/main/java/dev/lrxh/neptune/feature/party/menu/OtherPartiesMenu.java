package dev.lrxh.neptune.feature.party.menu;

import dev.lrxh.neptune.configs.impl.MenusLocale;
import dev.lrxh.neptune.feature.party.Party;
import dev.lrxh.neptune.feature.party.PartyService;
import dev.lrxh.neptune.providers.clickable.Replacement;
import dev.lrxh.neptune.utils.ItemBuilder;
import dev.lrxh.neptune.utils.ItemUtils;
import dev.lrxh.neptune.utils.PlayerUtil;
import dev.lrxh.neptune.utils.menu.Button;
import dev.lrxh.neptune.utils.menu.Filter;
import dev.lrxh.neptune.utils.menu.PaginatedMenu;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OtherPartiesMenu extends PaginatedMenu {
    private final Party myParty;

    public OtherPartiesMenu(Party myParty) {
        super(MenusLocale.PARTY_DUEL_TITLE.getString(), MenusLocale.PARTY_DUEL_SIZE.getInt(), Filter.valueOf(MenusLocale.PARTY_EVENTS_FILTER.getString()));
        this.myParty = myParty;
    }

    @Override
    public List<Button> getAllPagesButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        int i = MenusLocale.PARTY_DUEL_STARTING_SLOT.getInt();
        
        if (PartyService.get() == null || PartyService.get().getParties() == null) {
            return buttons;
        }
        
        for (Party party : PartyService.get().getParties().values()) {
            if (party == null) continue;
            if (party.equals(myParty)) continue;
            if (!party.isDuelRequests()) continue;
            buttons.add(new OtherPartyButton(i++, party));
        }

        return buttons;
    }

    private class OtherPartyButton extends Button {
        private final Party targetParty;

        public OtherPartyButton(int slot, Party targetParty) {
            super(slot);
            this.targetParty = targetParty;
        }

        @Override
        public void onClick(ClickType type, Player player) {
            new PartyDuelKitMenu(targetParty).open(player);
        }

        @Override
        public ItemStack getItemStack(Player player) {
            if (targetParty == null || targetParty.getLeader() == null) {
                return new ItemBuilder("BARRIER").name("&cInvalid Party").build();
            }
            
            ItemStack itemStack = PlayerUtil.getPlayerHead(targetParty.getLeader());
            List<String> names = new ArrayList<>();
            if (targetParty.getUsers() != null) {
                for (UUID userUUID : targetParty.getUsers()) {
                    Player playerInParty = Bukkit.getPlayer(userUUID);
                    if (playerInParty != null) {
                        names.add("&f" + playerInParty.getName());
                    }
                }
            }

            return new ItemBuilder(itemStack)
                    .name(MenusLocale.PARTY_DUEL_PARTY_TITLE.getString().replace("<leader>", targetParty.getLeaderName()))
                    .lore(ItemUtils.getLore(MenusLocale.PARTY_DUEL_PARTY_LORE.getStringList(), 
                            new Replacement("<members>", names),
                            new Replacement("<size>", String.valueOf(targetParty.getOnlineCount()))), player)
                    .build();
        }
    }
}
