package com.wjys.esplink.block;

import com.wjys.esplink.ESPLink;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;

public class EspControllerMenu extends AbstractContainerMenu {
    public static final MenuType<EspControllerMenu> TYPE =
            IMenuTypeExtension.create(EspControllerMenu::fromNetwork);

    private final BlockPos pos;
    private final ContainerLevelAccess access;

    public EspControllerMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(TYPE, containerId);
        this.pos = pos;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
    }

    public static EspControllerMenu fromNetwork(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        return new EspControllerMenu(containerId, inventory, pos);
    }

    public BlockPos getBlockPos() {
        return pos;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ESPLink.ESP_CONTROLLER_BLOCK.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
