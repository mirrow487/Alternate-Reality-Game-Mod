package com.mirrow.argmod.block;

import com.mirrow.argmod.ArgMod;
import com.mirrow.argmod.registry.ModComponents;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Old beige computer: a CRT monitor on top of a desktop unit with a tape slot.
 * The curved screen glass is drawn by the block entity renderer.
 */
public class CrtComputerBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty HAS_TAPE = BooleanProperty.create("has_tape");

	private static final Map<Direction, VoxelShape> SHAPES = Shapes4.of(new double[][] {
			{ 0.5, 0, 1, 15.5, 4, 15 },        // desktop unit
			{ 5, 4, 4, 11, 4.5, 10 },          // stand
			{ 1, 4.5, 1, 15, 15.5, 3 },        // bezel
			{ 1.5, 4.6, 3, 14.5, 15.2, 8 },    // tube front
			{ 3, 5.6, 8, 13, 14.2, 12 },       // tube middle
			{ 5, 7.4, 12, 11, 12.4, 14.6 },    // tube neck
	});

	public CrtComputerBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HAS_TAPE, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HAS_TAPE);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CrtComputerBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		if (!stack.has(ModComponents.TAPE)) {
			return InteractionResult.PASS;
		}
		if (!(level.getBlockEntity(pos) instanceof CrtComputerBlockEntity computer) || computer.hasTape()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			computer.insertTape(stack.copyWithCount(1), level.getGameTime());
			stack.consume(1, player);
			level.setBlock(pos, state.setValue(HAS_TAPE, true), Block.UPDATE_ALL);
			computer.sync();
			level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 1.0f, 0.8f);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isSecondaryUseActive()) {
			// Sneak + empty hand: eject the tape.
			if (level.getBlockEntity(pos) instanceof CrtComputerBlockEntity computer && computer.hasTape()) {
				if (!level.isClientSide()) {
					ItemStack tape = computer.ejectTape();
					if (!player.getInventory().add(tape)) {
						net.minecraft.world.Containers.dropItemStack(level, player.getX(), player.getY(), player.getZ(), tape);
					}
					level.setBlock(pos, state.setValue(HAS_TAPE, false), Block.UPDATE_ALL);
					computer.sync();
					level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 1.0f, 0.8f);
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			ArgMod.clientUseComputer.accept(pos);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
