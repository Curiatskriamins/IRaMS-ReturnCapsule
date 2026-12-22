package com.curiats.iramskr.block;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MachineCollisionShapes {
    private static final int[][] GLOBAL_BASE = {
            {-8,0,0,-6,3,16},
            {22,0,0,24,2,16},
            {-6,2,0,24,3,2},
            {22,2,2,24,10,14},
            {-6,2,14,24,3,16},
            {-8,3,0,24,4,1},
            {-9,3,1,25,4,2},
            {-10,3,2,-6,9,13},
            {24,3,2,26,9,13},
            {-9,3,13,-6,9,14},
            {24,3,13,25,9,14},
            {-8,3,14,24,4,16},
            {-8,4,0,-6,12,1},
            {22,4,0,24,10,2},
            {-9,4,1,-6,9,2},
            {24,4,1,25,9,2},
            {-8,4,14,-6,12,16},
            {22,4,14,24,10,16},
            {-2,8,4,18,10,12},
            {-8,9,1,-6,12,3},
            {-10,9,3,-6,10,13},
            {24,9,3,26,10,13},
            {-8,9,13,-6,12,14},
            {-6,10,0,24,12,3},
            {-9,10,3,25,13,13},
            {-6,10,13,24,12,16},
            {-7,12,0,23,13,3},
            {-7,12,13,23,21,15},
            {-7,13,1,23,14,3},
            {-8,13,3,24,14,13},
            {-5,13,15,21,14,16},
            {10,14,2,23,15,11},
            {-7,14,11,23,21,13},
            {-6,14,15,22,23,16},
            {13,18,6,20,19,11},
            {14,19,6,19,20,7},
            {13,19,7,14,20,10},
            {-6,19,8,9,21,11},
            {14,19,9,19,20,10},
            {22,19,9,23,21,11},
            {-6,20,6,9,21,8},
            {22,20,6,23,21,8},
            {14,20,7,18,21,8},
            {9,20,8,23,21,9},
            {14,20,9,18,21,10},
            {-6,21,4,22,22,5},
            {-7,21,5,23,25,7},
            {-8,21,7,24,24,14},
            {-7,21,14,23,25,15},
            {-7,22,4,23,24,5},
            {-5,23,15,21,24,16},
            {-6,24,4,22,25,5},
            {-7,24,7,23,25,14},
            {-6,25,5,22,26,13}
    };

    private static final int[][] CONSOLE_BASE = {
            {0,0,0,2,16,2},
            {14,0,0,16,14,2},
            {0,0,14,2,16,16},
            {14,0,14,16,14,16},
            {11,3,9,14,4,10},
            {4,4,5,8,12,14},
            {9,4,9,15,5,10},
            {10,5,9,15,6,10},
            {8,6,6,11,12,11},
            {11,6,9,15,10,10},
            {15,7,9,16,10,10},
            {16,9,9,17,10,10},
            {12,10,9,17,12,10},
            {8,10,11,11,12,13},
            {1,11,8,2,14,10},
            {14,11,8,15,14,9},
            {17,11,9,18,12,10},
            {4,12,4,12,14,13},
            {1,12,7,2,14,8},
            {14,12,7,15,14,8},
            {13,12,9,18,14,10},
            {1,12,10,2,14,11},
            {14,12,10,15,14,11},
            {1,13,6,2,14,7},
            {14,13,6,15,14,7},
            {1,13,11,2,14,12},
            {14,13,11,15,14,12},
            {14,14,0,16,16,1},
            {2,14,1,16,16,2},
            {0,14,2,16,16,14},
            {16,14,9,19,15,10},
            {2,14,14,16,16,16},
            {16,15,9,17,16,10},
            {0,16,1,16,17,4},
            {1,16,4,13,17,10},
            {14,16,4,15,17,16},
            {1,16,10,2,17,14},
            {3,16,10,13,17,12},
            {3,16,12,12,17,15},
            {15,16,14,16,17,16},
            {0,17,2,16,18,5},
            {1,17,5,6,18,10},
            {10,17,5,13,18,12},
            {14,17,5,15,18,13},
            {1,17,10,2,18,13},
            {14,17,14,16,18,16},
            {0,18,3,16,19,6},
            {1,18,6,2,19,12},
            {10,18,6,13,19,12},
            {14,18,6,15,19,12},
            {0,19,4,16,20,7},
            {1,19,7,2,20,11},
            {14,19,7,15,20,11},
            {0,20,5,16,21,8},
            {1,20,8,2,21,10},
            {14,20,8,15,21,10},
            {0,21,6,16,22,9},
            {0,22,7,16,23,8}
    };

    private static final VoxelShape[] GLOBAL = build(GLOBAL_BASE);
    private static final VoxelShape[] CONSOLE = build(CONSOLE_BASE);

    public static VoxelShape global(Direction facing) {
        return GLOBAL[turn(facing)];
    }

    public static VoxelShape console(Direction facing) {
        return CONSOLE[turn(facing)];
    }

    private static int turn(Direction facing) {
        return switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    private static VoxelShape[] build(int[][] boxes) {
        VoxelShape[] shapes = new VoxelShape[4];
        for (int turn = 0; turn < 4; turn++) {
            VoxelShape shape = Shapes.empty();
            for (int[] box : boxes) {
                int[] rotated = rotate(box, turn);
                shape = Shapes.or(shape, Shapes.box(
                        rotated[0] / 16.0D, rotated[1] / 16.0D, rotated[2] / 16.0D,
                        rotated[3] / 16.0D, rotated[4] / 16.0D, rotated[5] / 16.0D));
            }
            shapes[turn] = shape.optimize();
        }
        return shapes;
    }

    private static int[] rotate(int[] box, int quarterTurns) {
        if (quarterTurns == 0) {
            return box;
        }
        if (quarterTurns == 1) {
            return new int[]{16 - box[5], box[1], box[0], 16 - box[2], box[4], box[3]};
        }
        if (quarterTurns == 2) {
            return new int[]{16 - box[3], box[1], 16 - box[5], 16 - box[0], box[4], 16 - box[2]};
        }
        return new int[]{box[2], box[1], 16 - box[3], box[5], box[4], 16 - box[0]};
    }

    private MachineCollisionShapes() {
    }
}
