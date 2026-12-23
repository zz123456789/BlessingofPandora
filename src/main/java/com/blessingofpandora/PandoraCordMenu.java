package com.blessingofpandora;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;

import static com.blessingofpandora.PandoraCordContents.SIZE;

public final class PandoraCordMenu extends AbstractContainerMenu
{
    public static final int CENTER_X = 88, CENTER_Y = 58, INVENTORY_Y = 120;
    // Start below the knot, proceeding clockwise. Lower right is reserved for the knot.
    private static final int[] DX = {0, -24, -33, -24, 0, 24, 33};
    private static final int[] DY = {33, 24, 0, -24, -33, -24, 0};

    private final Inventory inventory;
    private final int cordSlot;
    private final ItemStack cord;
    private final SimpleContainer sockets = new SimpleContainer(SIZE);
    private final ItemStack[] saved = new ItemStack[SIZE];
    private Slot locked;
    private boolean closed;

    public static void open(Player player, InteractionHand hand)
    {
        if (!(player instanceof ServerPlayer server) || !player.isAlive() || player.isSpectator()
                || player.containerMenu != player.inventoryMenu) return;
        var held = player.getItemInHand(hand);
        if (!PandoraCordContents.isCord(held) || held.getCount() != 1) return;
        int slot = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : player.getInventory().selected;
        var provider = new SimpleMenuProvider((id, inv, owner) -> new PandoraCordMenu(id, inv, slot),
                held.getHoverName());
        NetworkHooks.openScreen(server, provider, buffer -> buffer.writeByte(slot));
    }

    public PandoraCordMenu(int id, Inventory inventory, FriendlyByteBuf data)
    {
        this(id, inventory, data != null && data.isReadable() ? data.readUnsignedByte() : -1);
    }

    public PandoraCordMenu(int id, Inventory inventory, int cordSlot)
    {
        super(BlessingOfPandora.CORD_MENU.get(), id);
        this.inventory = inventory;
        this.cordSlot = cordSlot;
        this.cord = Inventory.isHotbarSlot(cordSlot) || cordSlot == Inventory.SLOT_OFFHAND
                ? inventory.getItem(cordSlot) : ItemStack.EMPTY;

        for (int i = 0; i < SIZE; i++)
        {
            ItemStack bead = PandoraCordContents.get(cord, i);
            sockets.setItem(i, bead);
            saved[i] = bead.copy();
            addSlot(new Slot(sockets, i, CENTER_X + DX[i] - 8, CENTER_Y + DY[i] - 8)
            {
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) { return BlessingOfPandoraConfig.cordEnabled() && PandoraCordContents.accepts(stack); }
            });
        }
        if (!inventory.player.level().isClientSide) sockets.addListener(ignored -> saveChanges());

        for (int i = 0; i < 27; i++)
        {
            addSlot(new Slot(inventory, 9 + i, 8 + (i % 9) * 18, INVENTORY_Y + (i / 9) * 18));
        }
        for (int i = 0; i < 9; i++)
        {
            int x = 8 + i * 18;
            if (i == cordSlot)
            {
                locked = addSlot(new Slot(inventory, i, x, INVENTORY_Y + 58)
                {
                    @Override public boolean mayPickup(Player player) { return false; }
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
            else addSlot(new Slot(inventory, i, x, INVENTORY_Y + 58));
        }
    }

    // Persist each edit, including removals, before any disconnect, death or hand change.
    // The menu only mirrors the cord. Closing must never drop or return a second set of beads.
    private void saveChanges()
    {
        if (!stillValid(inventory.player)) return;
        for (int i = 0; i < SIZE; i++)
        {
            ItemStack current = sockets.getItem(i);
            if (!ItemStack.matches(saved[i], current) && PandoraCordContents.set(cord, i, current))
            {
                saved[i] = current.copy();
                inventory.setChanged();
            }
        }
    }

    @Override
    public boolean stillValid(Player player)
    {
        if (closed || player != inventory.player || !player.isAlive() || player.isSpectator()) return false;
        // The client receives replacement stack instances from vanilla's menu synchronization.
        if (player.level().isClientSide) return true;
        return (cordSlot == Inventory.SLOT_OFFHAND || inventory.selected == cordSlot)
                && cord.getCount() == 1 && inventory.getItem(cordSlot) == cord && PandoraCordContents.isCord(cord);
    }

    @Override
    public void removed(Player player)
    {
        closed = true;
        super.removed(player);
    }

    @Override
    public void clicked(int index, int button, ClickType type, Player player)
    {
        if (!stillValid(player) || index >= slots.size() || (index >= 0 && getSlot(index) == locked)) return;
        if (index < 0 && (index != -999 || (type != ClickType.PICKUP && type != ClickType.QUICK_CRAFT))) return;
        // A number key or the offhand key can move the cord without clicking the locked slot.
        if (type == ClickType.SWAP && (button == cordSlot
                || (!Inventory.isHotbarSlot(button) && button != Inventory.SLOT_OFFHAND))) return;
        if (type == ClickType.CLONE) return;
        if (type == ClickType.QUICK_CRAFT && (getQuickcraftType(button) >= 2
                || (getQuickcraftHeader(button) == 1 && index < 0)))
        {
            resetQuickCraft();
            return;
        }
        super.clicked(index, button, type, player);
    }

    @Override
    public boolean canDragTo(Slot slot)
    {
        return slot != locked && super.canDragTo(slot);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot)
    {
        return slot != locked && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot source = getSlot(index);
        if (source == locked || !source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = source.getItem();
        ItemStack original = stack.copy();
        if (index < SIZE)
        {
            if (!moveItemStackTo(stack, SIZE, slots.size(), true)) return ItemStack.EMPTY;
        }
        else if (!BlessingOfPandoraConfig.cordEnabled() || !PandoraCordContents.accepts(stack)
                || !moveItemStackTo(stack, 0, SIZE, false))
        {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return original;
    }
}
