package dev.lrxh.neptune.feature.party.menu;

import dev.lrxh.neptune.API;
import dev.lrxh.neptune.Neptune;
import dev.lrxh.neptune.configs.impl.MenusLocale;
import dev.lrxh.neptune.feature.party.Party;
import dev.lrxh.neptune.game.kit.Kit;
import dev.lrxh.neptune.game.kit.KitService;
import dev.lrxh.neptune.game.kit.impl.KitRule;
import dev.lrxh.neptune.utils.CC;
import dev.lrxh.neptune.utils.ItemBuilder;
import dev.lrxh.neptune.utils.menu.Button;
import dev.lrxh.neptune.utils.menu.Filter;
import dev.lrxh.neptune.utils.menu.Menu;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class PartyDuelKitMenu extends Menu {
    private final Party targetParty;

    public PartyDuelKitMenu(Party targetParty) {
        super(MenusLocale.DUEL_TITLE.getString(), MenusLocale.DUEL_SIZE.getInt(), Filter.valueOf(MenusLocale.DUEL_FILTER.getString()));
        this.targetParty = targetParty;
    }

    @Override
    public List<Button> getButtons(Player player) {
        List<Button> buttons = new ArrayList<>();

        for (Kit kit : KitService.get().kits) {
            if (kit.getRules().get(KitRule.HIDDEN)) continue;
            if (kit.is(KitRule.ALLOW_PARTY)) {
                buttons.add(new PartyDuelKitButton(kit.getSlot(), kit, targetParty));
            }
        }

        return buttons;
    }

    private static class PartyDuelKitButton extends Button {
        private final Kit kit;
        private final Party targetParty;

        public PartyDuelKitButton(int slot, Kit kit, Party targetParty) {
            super(slot);
            this.kit = kit;
            this.targetParty = targetParty;
        }

        @Override
        public ItemStack getItemStack(Player player) {
            return new ItemBuilder(kit.getIcon())
                    .name(MenusLocale.DUEL_ITEM_NAME.getString().replace("<kit>", kit.getDisplayName()))
                    .lore(MenusLocale.DUEL_LORE.getStringList(), player)
                    .build();
        }

        @Override
        public void onClick(ClickType type, Player player) {
            var profile = API.getProfile(player);
            if (profile == null || profile.getGameData() == null) {
                player.sendMessage(CC.color("&cError loading profile!"));
                player.closeInventory();
                return;
            }
            
            Party senderParty = profile.getGameData().getParty();
            if (senderParty == null) {
                player.sendMessage(CC.color("&cYou are not in a party!"));
                player.closeInventory();
                return;
            }

            kit.getRandomArena().thenAccept(arena -> {
                if (arena == null) {
                    player.sendMessage(CC.error("No arena found, please contact an admin"));
                    return;
                }

                Bukkit.getScheduler().runTask(Neptune.get(), () -> {
                    senderParty.sendDuelRequest(targetParty, kit, arena);
                    player.closeInventory();
                });
            });
        }
    }
}
