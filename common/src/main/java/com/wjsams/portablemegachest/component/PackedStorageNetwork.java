package com.wjsams.portablemegachest.component;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * A whole storage network packed into a Portable Mega Wrench.
 *
 * <p>Offsets are relative to the clicked anchor block at pickup. {@code pickupFacing} is the
 * player's horizontal facing when the network was picked up; placement rotates the layout by the
 * difference from the new facing. Full item stacks persist to disk. The network codec sends only
 * offsets, kinds, facings, and {@code totalItems}, so client tooltips and previews stay small even
 * for networks full of Netherite chests.
 */
public record PackedStorageNetwork(Direction pickupFacing, int totalItems, List<PackedBlock> blocks) {
    public enum Kind implements StringRepresentable {
        MEGA_CHEST("mega_chest"),
        MEGA_SHULKER_BOX("mega_shulker_box"),
        CRAFTING_TABLE("crafting_table"),
        MEGA_FURNACE("mega_furnace");

        private final String serializedName;

        Kind(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }

        /** Storage members count toward the wrench limit; tables and furnaces are connectors. */
        public boolean isStorage() {
            return this == MEGA_CHEST || this == MEGA_SHULKER_BOX;
        }
    }

    /** One block of the packed footprint. {@code stack} is empty for crafting tables and on the client. */
    public record PackedBlock(BlockPos offset, Kind kind, Direction facing, ItemStack stack) {
        public PackedBlock {
            offset = offset.immutable();
            stack = stack == null ? ItemStack.EMPTY : stack;
        }
    }

    public static final Codec<Kind> KIND_CODEC = StringRepresentable.fromEnum(Kind::values);

    public static final Codec<PackedBlock> BLOCK_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(PackedBlock::offset),
            KIND_CODEC.fieldOf("kind").forGetter(PackedBlock::kind),
            Direction.CODEC.fieldOf("facing").forGetter(PackedBlock::facing),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("stack", ItemStack.EMPTY).forGetter(PackedBlock::stack)
    ).apply(instance, PackedBlock::new));

    public static final Codec<PackedStorageNetwork> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Direction.CODEC.fieldOf("pickup_facing").forGetter(PackedStorageNetwork::pickupFacing),
            Codec.INT.optionalFieldOf("total_items", 0).forGetter(PackedStorageNetwork::totalItems),
            BLOCK_CODEC.listOf().fieldOf("blocks").forGetter(PackedStorageNetwork::blocks)
    ).apply(instance, PackedStorageNetwork::new));

    private static final StreamCodec<ByteBuf, Kind> KIND_STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(i -> Kind.values()[i], Kind::ordinal);

    /** Wire block: offset, kind, and facing only; contents never leave the server. */
    private static final StreamCodec<ByteBuf, PackedBlock> BLOCK_STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PackedBlock::offset,
            KIND_STREAM_CODEC, PackedBlock::kind,
            Direction.STREAM_CODEC, PackedBlock::facing,
            (offset, kind, facing) -> new PackedBlock(offset, kind, facing, ItemStack.EMPTY));

    public static final StreamCodec<ByteBuf, PackedStorageNetwork> STREAM_CODEC = StreamCodec.composite(
            Direction.STREAM_CODEC, PackedStorageNetwork::pickupFacing,
            ByteBufCodecs.VAR_INT, PackedStorageNetwork::totalItems,
            BLOCK_STREAM_CODEC.apply(ByteBufCodecs.list()), PackedStorageNetwork::blocks,
            PackedStorageNetwork::new);

    public PackedStorageNetwork {
        blocks = List.copyOf(blocks);
    }

    public int count(Kind kind) {
        int n = 0;
        for (PackedBlock block : blocks) {
            if (block.kind() == kind) {
                n++;
            }
        }
        return n;
    }

    /** Mega Chests plus Mega Shulker Boxes: the members that count toward the wrench limit. */
    public int storageCount() {
        int n = 0;
        for (PackedBlock block : blocks) {
            if (block.kind().isStorage()) {
                n++;
            }
        }
        return n;
    }

    public int tableCount() {
        return count(Kind.CRAFTING_TABLE);
    }

    public int furnaceCount() {
        return count(Kind.MEGA_FURNACE);
    }

    /** Vertical lift needed so the lowest block sits at {@code y >= 0} (handles packs saved before bottom-anchoring). */
    public int yLift() {
        int minY = 0;
        for (PackedBlock block : blocks) {
            minY = Math.min(minY, block.offset().getY());
        }
        return -minY;
    }
}
