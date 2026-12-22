package me.cryo.zombieroolclassic;

import com.mojang.brigadier.*;
import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.commands.Commands.*;

public final class ClassicCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("zrc").requires(s -> s.hasPermission(2))
             .then(literal("perk").then(literal("price").then(argument("type",StringArgumentType.word()).suggests((c,b)->SharedSuggestionProvider.suggest(java.util.Arrays.stream(Perks.Kind.values()).map(k->k.id),b)).then(argument("amount",IntegerArgumentType.integer(0,100000)).executes(c->run(c,()->{var level=c.getSource().getLevel();if(Match.get(level).active)throw new IllegalStateException("Édition uniquement");String id=StringArgumentType.getString(c,"type");var kind=Perks.Kind.valueOf(id.toUpperCase(java.util.Locale.ROOT));var map=ClassicMap.get(level);map.perkPrices.put(kind.id,IntegerArgumentType.getInteger(c,"amount"));map.setDirty();}))))))
            .then(literal("bonus").then(argument("type",StringArgumentType.word()).suggests((c,b)->SharedSuggestionProvider.suggest(java.util.Arrays.stream(Bonuses.Kind.values()).map(Bonuses.Kind::id),b)).executes(c->run(c,()->Bonuses.activate(c.getSource().getLevel(),Bonuses.Kind.valueOf(StringArgumentType.getString(c,"type").toUpperCase(java.util.Locale.ROOT)),30))).then(argument("seconds",IntegerArgumentType.integer(1,3600)).executes(c->run(c,()->Bonuses.activate(c.getSource().getLevel(),Bonuses.Kind.valueOf(StringArgumentType.getString(c,"type").toUpperCase(java.util.Locale.ROOT)),IntegerArgumentType.getInteger(c,"seconds")))))))
            .then(literal("flesh").executes(c->run(c,()->Match.tell(c.getSource().getPlayerOrException(),Component.translatable("zrc.hud.flesh",Loadout.wallet(c.getSource().getPlayerOrException())))))
                .then(literal("add").then(argument("amount",IntegerArgumentType.integer(1,1000000)).executes(c->run(c,()->{var player=c.getSource().getPlayerOrException();Loadout.credit(player,IntegerArgumentType.getInteger(c,"amount"));Network.inventory(player);Match.tell(player,Component.translatable("zrc.hud.flesh",Loadout.wallet(player)));})))))
            .then(literal("box").executes(c->run(c,()->{var p=c.getSource().getPlayerOrException();if(Match.get(p.serverLevel()).active)throw new IllegalStateException("Édition uniquement");var pos=Interaction.target(p);if(pos==null||!Purchases.doubleChest(p,pos))throw new IllegalArgumentException("Vise un double coffre");var map=ClassicMap.get(p.serverLevel());pos=MysteryBox.canonical(p.serverLevel(),pos);if(!map.mysteryLocations.remove(pos))map.mysteryLocations.add(pos);map.setDirty();})))
            .then(literal("spawner").then(argument("start",StringArgumentType.string()).then(argument("stop",StringArgumentType.string()).executes(c->run(c,()->{var p=c.getSource().getPlayerOrException();if(Match.get(p.serverLevel()).active)throw new IllegalStateException("Édition uniquement");var pos=Interaction.target(p);if(pos==null||!(p.level().getBlockState(pos).getBlock() instanceof MarkerBlock))throw new IllegalArgumentException("Vise un spawner");Channels.configure(p.serverLevel(),pos,StringArgumentType.getString(c,"start"),StringArgumentType.getString(c,"stop"));})))))
            .then(literal("start").executes(c -> run(c, () -> Match.get(c.getSource().getLevel()).start())))
            .then(literal("stop").executes(c -> run(c, () -> Match.get(c.getSource().getLevel()).stop())))
            .then(literal("reload").executes(c -> run(c, () -> Packs.reload(c.getSource().getLevel()))))
            .then(literal("spawners").executes(c->EnemySpawns.report(c.getSource())))
            .then(literal("status").executes(c -> { var m = Match.get(c.getSource().getLevel()); c.getSource().sendSuccess(() -> m.active?Component.translatable("zrc.hud.wave",m.wave):Component.translatable("zrc.status.editing"), false); return 1; }))
            .then(literal("fog").then(literal("off").executes(c -> run(c, () -> { var map = ClassicMap.get(c.getSource().getLevel()); map.fogEnabled = false; map.setDirty(); Match.get(c.getSource().getLevel()).sync(); })))
                .then(argument("near", FloatArgumentType.floatArg(0, 512)).then(argument("far", FloatArgumentType.floatArg(1, 512)).executes(c -> run(c, () -> {
                    float near = FloatArgumentType.getFloat(c,"near"), far = FloatArgumentType.getFloat(c,"far"); if (near >= far) throw new IllegalArgumentException("near doit être inférieur à far");
                    var map = ClassicMap.get(c.getSource().getLevel()); map.fogNear = near; map.fogFar = far; map.fogEnabled = true; map.setDirty(); Match.get(c.getSource().getLevel()).sync();
                })))))
            .then(literal("gun").then(argument("id", StringArgumentType.word()).suggests((c,b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(GunSpec.BUILTIN.keySet().stream(), Packs.get(c.getSource().getLevel()).custom.keySet().stream()), b)).executes(c -> run(c, () -> {
                String id = StringArgumentType.getString(c,"id"); if (!GunSpec.BUILTIN.containsKey(id) && !Packs.get(c.getSource().getLevel()).custom.containsKey(id)) throw new IllegalArgumentException("Arme inconnue");
                var p = c.getSource().getPlayer(); if (p == null) throw new IllegalArgumentException("Commande réservée aux joueurs"); var stack = GunItem.stack(id); GunItem.prepare(p.serverLevel(), stack); if (Payment.room(p,stack)) p.getInventory().add(stack);
            }))))
            .then(literal("kit").executes(c->run(c,()->{var p=c.getSource().getPlayer();if(p!=null){Network.kitMetadata(p);Network.menu(p,"kit");}})).then(argument("slot", IntegerArgumentType.integer(0,31)).then(argument("preset", StringArgumentType.string()).executes(c -> run(c, () -> TextureKit.apply(c.getSource().getLevel(), IntegerArgumentType.getInteger(c,"slot"), StringArgumentType.getString(c,"preset")))))))
            .then(literal("shop").then(literal("price").then(argument("price", IntegerArgumentType.integer(0,100000)).executes(c -> run(c, () -> { var data = shop(c); data.price = IntegerArgumentType.getInteger(c,"price"); data.setChanged(); }))))
                .then(literal("channels").then(argument("channels",StringArgumentType.string()).executes(c->run(c,()->{String channels=StringArgumentType.getString(c,"channels");Channels.parse(channels);var data=shop(c);data.channels=channels;data.setChanged();}))))
                .then(literal("item").executes(c -> run(c, () -> { var data = shop(c); var p = c.getSource().getPlayer(); if (p == null || p.getMainHandItem().isEmpty()) throw new IllegalArgumentException("Tiens l'item à vendre"); data.item = p.getMainHandItem().copy(); data.setChanged(); })))
                .then(literal("region").then(argument("from", BlockPosArgument.blockPos()).then(argument("to", BlockPosArgument.blockPos()).executes(c -> run(c, () -> {
                    var data = shop(c); var from = BlockPosArgument.getBlockPos(c,"from"); var to = BlockPosArgument.getBlockPos(c,"to");
                    long volume = (Math.abs((long)from.getX()-to.getX())+1)*(Math.abs((long)from.getY()-to.getY())+1)*(Math.abs((long)from.getZ()-to.getZ())+1);
                    if (volume > 4096) throw new IllegalArgumentException("4096 blocs maximum"); data.from = from; data.to = to; data.setChanged();
                }))))))
            .then(literal("prices").then(argument("box", IntegerArgumentType.integer(0,100000)).then(argument("punch", IntegerArgumentType.integer(0,100000)).executes(c -> run(c, () -> {
                var map = ClassicMap.get(c.getSource().getLevel()); map.boxPrice = IntegerArgumentType.getInteger(c,"box"); map.punchPrice = IntegerArgumentType.getInteger(c,"punch"); map.setDirty();
            }))))));
    }
    private interface Work { void run() throws Exception; }
    private static int run(CommandContext<CommandSourceStack> c, Work work) {
        try { work.run(); return 1; }
        catch (Exception e) { c.getSource().sendFailure(Component.literal("Classic: ").append(Text.of(e.getMessage()==null?"Error":e.getMessage()))); return 0; }
    }
    private static ShopBlock.Data shop(CommandContext<CommandSourceStack> c) {
        if (Match.get(c.getSource().getLevel()).active) throw new IllegalStateException("Arrête la partie pour configurer les achats");
        var player = c.getSource().getPlayer(); if (player == null) throw new IllegalArgumentException("Vise un bloc d'achat");
        if (player.pick(6, 0, false) instanceof BlockHitResult hit && player.level().getBlockEntity(hit.getBlockPos()) instanceof ShopBlock.Data data) return data;
        throw new IllegalArgumentException("Vise un Buyable Obstacle ou Buyable Weapon");
    }
}
