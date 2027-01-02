package com.visualizador;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record AjustesPayload(BlockPos pos, Ajustes ajustes) implements CustomPacketPayload {
    public static final Type<AjustesPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("visualizador", "ajustes"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AjustesPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                Ajustes a = p.ajustes();
                buf.writeBlockPos(p.pos());
                buf.writeFloat(a.tamano()).writeFloat(a.altura()).writeFloat(a.brillo());
                buf.writeFloat(a.sensibilidad()).writeFloat(a.giro());
                buf.writeInt(a.calidad()).writeInt(a.modo()).writeInt(a.color1()).writeInt(a.color2());
            },
            buf -> new AjustesPayload(buf.readBlockPos(), new Ajustes(
                    buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt())));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
