package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.registry.ModItems;
import com.curiats.returncapsule.util.NewOrderStorage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public class NewOrderGuiWithdrawMixin {
    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$withdrawSpecial(int slotId, int button, ClickType type, Player player,
                                               CallbackInfo ci) {
        if (!(player instanceof ServerPlayer server) || type != ClickType.PICKUP || button != 1) {
            return;
        }
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (!menu.getCarried().isEmpty() || slotId < 0 || slotId >= menu.slots.size()) {
            return;
        }
        ItemStack stack = menu.getSlot(slotId).getItem();
        if (stack.is(ModItems.POLYCRYSTALLINE_MATRIX_CORE.get())) {
            CompoundTag record = NewOrderStorage.takeLastRecord(server);
            if (record == null) {
                return;
            }
            ItemStack crystal = NewOrderStorage.crystalFromRecord(record);
            if (crystal.isEmpty()) {
                return;
            }
            if (!server.getInventory().add(crystal)) {
                server.drop(crystal, false);
            }
            server.displayClientMessage(
                    Component.translatable("message.returncapsule.new_order.withdrawn"), true);
            menu.broadcastChanges();
            ci.cancel();
            return;
        }
        if (!stack.is(ModItems.NEW_ORDER.get())) {
            return;
        }
        CompoundTag record = NewOrderStorage.specialRecord(stack);
        if (record == null) {
            return;
        }
        ItemStack crystal = NewOrderStorage.crystalFromRecord(record);
        if (crystal.isEmpty()) {
            return;
        }
        NewOrderStorage.clearSpecialRecord(stack);
        if (!server.getInventory().add(crystal)) {
            server.drop(crystal, false);
        }
        server.displayClientMessage(
                Component.translatable("message.returncapsule.new_order.withdrawn"), true);
        menu.broadcastChanges();
        ci.cancel();
    }
}
