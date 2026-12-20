package net.Indyuce.mmoitems.paper;

import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ConsumableTypesBridgeMock;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.Indyuce.mmoitems.server.ServerAdapter;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static io.papermc.paper.datacomponent.DataComponentTypes.CONSUMABLE;
import static org.junit.jupiter.api.Assertions.*;

class PaperItemTest {
    @BeforeEach
    void startServer() {
        MockBukkit.mock();
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void changingDrinkTimeKeepsSoundAnimationParticlesAndEffects() {
        ItemStack drink = ItemStack.of(Material.MILK_BUCKET);
        Consumable original = Consumable.consumable().consumeSeconds(2f)
                .animation(ItemUseAnimation.DRINK).sound(Key.key("entity.generic.drink"))
                .hasConsumeParticles(false).addEffect(new ConsumableTypesBridgeMock().clearAllStatusEffects()).build();
        drink.setData(CONSUMABLE, original);
        ConsumableConsumeSeconds.setConsumeSeconds(drink, 0.75f);

        Consumable changed = drink.getData(CONSUMABLE);
        assertNotNull(changed);
        assertEquals(0.75f, changed.consumeSeconds());
        assertEquals(original.animation(), changed.animation());
        assertEquals(original.sound(), changed.sound());
        assertEquals(original.hasConsumeParticles(), changed.hasConsumeParticles());
        assertEquals(original.consumeEffects(), changed.consumeEffects());
    }

    @Test
    void zeroSecondsMakesAnOrdinaryItemInstantlyConsumable() {
        ItemStack stack = ItemStack.of(Material.PAPER, 5);
        assertNull(stack.getData(CONSUMABLE));
        ConsumableConsumeSeconds.setConsumeSeconds(stack, 0f);
        assertEquals(0f, stack.getData(CONSUMABLE).consumeSeconds());
        assertEquals(5, stack.getAmount());
    }

    @Test
    void replacesLiteralNameTokensWithoutInterpretingTheItemName() {
        ItemStack stack = ItemStack.of(Material.IRON_SWORD);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text("Kiếm $1"));
        ServerAdapter.paper().setDisplayName(stack, meta, "§6{name} / {name}");
        assertEquals("Kiếm $1 / Kiếm $1", PlainTextComponentSerializer.plainText().serialize(meta.displayName()));
    }
}
