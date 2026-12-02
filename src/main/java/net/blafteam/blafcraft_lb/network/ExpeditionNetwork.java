package net.blafteam.blafcraft_lb.network;

import net.blafteam.blafcraft_lb.BlafCraft_LB;
import net.blafteam.blafcraft_lb.Content;
import net.blafteam.blafcraft_lb.client.ExpeditionClient;
import net.blafteam.blafcraft_lb.expedition.*;
import net.blafteam.blafcraft_lb.puppet.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** На клиент уходят снимки состояния. Координаты, расходники и содержимое груза меняет сервер. */
public final class ExpeditionNetwork {
    public record Air(boolean fog, int charge, int vision) implements CustomPacketPayload {
        static final Type<Air> ID = new Type<>(BlafCraft_LB.id("air"));
        Air(FriendlyByteBuf buf) { this(buf.readBoolean(), buf.readVarInt(), buf.readVarInt()); }
        void write(FriendlyByteBuf buf) {
            buf.writeBoolean(fog);
            buf.writeVarInt(charge);
            buf.writeVarInt(vision);
        }
        public Type<Air> type() { return ID; }
    }

    public record Journal(int chapter, int surface, boolean inside) implements CustomPacketPayload {
        static final Type<Journal> ID = new Type<>(BlafCraft_LB.id("journal"));
        Journal(FriendlyByteBuf buf) { this(buf.readVarInt(), buf.readInt(), buf.readBoolean()); }
        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(chapter);
            buf.writeInt(surface);
            buf.writeBoolean(inside);
        }
        public Type<Journal> type() { return ID; }
    }

    public record Console(boolean open, int mana, int hull, int used, int slots, boolean induction, int x, int z, String tiles)
            implements CustomPacketPayload {
        static final Type<Console> ID = new Type<>(BlafCraft_LB.id("console"));
        Console(FriendlyByteBuf buf) {
            this(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readUtf(PuppetControl.GRID * PuppetControl.GRID));
        }

        void write(FriendlyByteBuf buf) {
            buf.writeBoolean(open);
            buf.writeVarInt(mana);
            buf.writeVarInt(hull);
            buf.writeVarInt(used);
            buf.writeVarInt(slots);
            buf.writeBoolean(induction);
            buf.writeInt(x);
            buf.writeInt(z);
            buf.writeUtf(tiles);
        }
        public Type<Console> type() { return ID; }
    }

    public record Cross() implements CustomPacketPayload {
        static final Type<Cross> ID = new Type<>(BlafCraft_LB.id("cross"));
        public Type<Cross> type() { return ID; }
    }

    public record Input(PuppetControl.Action action) implements CustomPacketPayload {
        static final Type<Input> ID = new Type<>(BlafCraft_LB.id("input"));
        Input(FriendlyByteBuf buf) { this(buf.readEnum(PuppetControl.Action.class)); }
        void write(FriendlyByteBuf buf) { buf.writeEnum(action); }
        public Type<Input> type() { return ID; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var channel = event.registrar("1");
        channel.playToClient(Air.ID, StreamCodec.ofMember(Air::write, Air::new), (p, ctx) -> ExpeditionClient.air(p));
        channel.playToClient(Journal.ID, StreamCodec.ofMember(Journal::write, Journal::new), (p, ctx) -> ExpeditionClient.journal(p));
        channel.playToClient(Console.ID, StreamCodec.ofMember(Console::write, Console::new), (p, ctx) -> ExpeditionClient.console(p));
        channel.playToServer(Cross.ID, StreamCodec.unit(new Cross()), (p, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player && (player.getMainHandItem().is(Content.JOURNAL.get())
                    || player.getOffhandItem().is(Content.JOURNAL.get()))) Travel.cross(player);
        });
        channel.playToServer(Input.ID, StreamCodec.ofMember(Input::write, Input::new), (p, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) PuppetControl.handle(player, p.action());
        });
    }

    public static void openJournal(ServerPlayer player) {
        var world = player.server.getLevel(Season.WORLD);
        if (world == null) return;
        var season = Season.get(world);
        PacketDistributor.sendToPlayer(player, new Journal(season.chapter().ordinal(), season.surfaceY(), player.level() == world));
    }

    public static void air(ServerPlayer player, boolean fog, int charge, int vision) {
        PacketDistributor.sendToPlayer(player, new Air(fog, charge, vision));
    }

    public static void console(ServerPlayer player, SteamPuppet puppet, boolean open, String tiles) {
        int used = 0;
        var cargo = puppet.cargo();
        for (int i = 0; i < cargo.getContainerSize(); i++) if (!cargo.getItem(i).isEmpty()) used++;
        PacketDistributor.sendToPlayer(player, new Console(open, puppet.mana(), (int) puppet.getHealth(), used,
            cargo.getContainerSize(), puppet.induction(), puppet.getBlockX(), puppet.getBlockZ(), tiles));
    }

    public static void lostSignal(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Console(false, -1, 0, 0, 0, false, 0, 0, ""));
    }

    private ExpeditionNetwork() {}
}
