package com.visualizador;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class ProyectorBlockEntity extends BlockEntity {
    private Ajustes ajustes = Ajustes.INICIALES;

    public ProyectorBlockEntity(BlockPos pos, BlockState state) {
        super(VisualizadorMod.PROYECTOR_ENTITY, pos, state);
    }

    public Ajustes ajustes() {
        return ajustes;
    }

    public void aplicar(Ajustes nuevos) {
        ajustes = nuevos.validados();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putFloat("tamano", ajustes.tamano());
        out.putFloat("altura", ajustes.altura());
        out.putFloat("brillo", ajustes.brillo());
        out.putFloat("sensibilidad", ajustes.sensibilidad());
        out.putFloat("giro", ajustes.giro());
        out.putInt("calidad", ajustes.calidad());
        out.putInt("modo", ajustes.modo());
        out.putInt("color1", ajustes.color1());
        out.putInt("color2", ajustes.color2());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        Ajustes d = Ajustes.INICIALES;
        // bloques guardados con la versión 2.0: convertir tono/saturación
        int anterior = Mth.hsvToRgb(Math.max(0f, in.getFloatOr("tono", 0.52f)) % 1f,
                Mth.clamp(in.getFloatOr("saturacion", 0.75f), 0f, 1f), 1f);
        aplicar(new Ajustes(in.getFloatOr("tamano", d.tamano()), in.getFloatOr("altura", d.altura()),
                in.getFloatOr("brillo", d.brillo()), in.getFloatOr("sensibilidad", d.sensibilidad()),
                in.getFloatOr("giro", d.giro()), in.getIntOr("calidad", d.calidad()),
                in.getIntOr("modo", in.getBooleanOr("arcoiris", false) ? 2 : 0),
                in.getIntOr("color1", anterior), in.getIntOr("color2", d.color2())));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
