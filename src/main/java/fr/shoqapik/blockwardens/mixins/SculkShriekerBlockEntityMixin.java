package fr.shoqapik.blockwardens.mixins;

import fr.shoqapik.blockwardens.BlockWardens;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SculkShriekerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SculkShriekerBlockEntity.class)
public abstract class SculkShriekerBlockEntityMixin extends BlockEntity {

    protected SculkShriekerBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * Intercepta el intento de invocar al Warden.
     * Si la Ancient City ya tuvo un Warden derrotado, cancela la invocación.
     */
    @Inject(method = "trySummonWarden", at = @At("HEAD"), cancellable = true)
    private void onTrySummonWarden(ServerLevel level, CallbackInfoReturnable<Boolean> cir) {
        if (BlockWardens.isWardenBlocked(this.getBlockPos())) {
            cir.setReturnValue(false);
        }
    }
}
