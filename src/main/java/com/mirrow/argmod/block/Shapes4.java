package com.mirrow.argmod.block;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Builds one shape per horizontal facing from boxes written for "north". */
final class Shapes4 {
	private Shapes4() {
	}

	static Map<Direction, VoxelShape> of(double[][] boxes) {
		Map<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
		for (Direction d : new Direction[] { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST }) {
			VoxelShape shape = Shapes.empty();
			for (double[] b : boxes) {
				double[] r = rotate(b, d);
				shape = Shapes.or(shape, Block.box(r[0], r[1], r[2], r[3], r[4], r[5]));
			}
			map.put(d, shape.optimize());
		}
		return map;
	}

	/** Same rotation as the blockstate "y" values: east = 90, south = 180, west = 270. */
	private static double[] rotate(double[] b, Direction d) {
		double x1 = b[0], z1 = b[2], x2 = b[3], z2 = b[5];
		double nx1, nz1, nx2, nz2;
		switch (d) {
			case EAST -> { nx1 = 16 - z2; nx2 = 16 - z1; nz1 = x1; nz2 = x2; }
			case SOUTH -> { nx1 = 16 - x2; nx2 = 16 - x1; nz1 = 16 - z2; nz2 = 16 - z1; }
			case WEST -> { nx1 = z1; nx2 = z2; nz1 = 16 - x2; nz2 = 16 - x1; }
			default -> { nx1 = x1; nx2 = x2; nz1 = z1; nz2 = z2; }
		}
		return new double[] { nx1, b[1], nz1, nx2, b[4], nz2 };
	}
}
