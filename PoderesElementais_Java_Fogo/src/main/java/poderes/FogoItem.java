package poderes;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

/** Segure o botão direito para carregar (nível 1 a 3) e solte. */
public class FogoItem extends Item {
    private static final int[] RECARGA = {40, 80, 120, 200, 400};
    private final int n;

    public FogoItem(Settings s, int n) { super(s); this.n = n; }

    @Override
    public TypedActionResult<ItemStack> use(World w, PlayerEntity p, Hand h) {
        p.setCurrentHand(h);
        return TypedActionResult.consume(p.getStackInHand(h));
    }

    @Override
    public int getMaxUseTime(ItemStack s, LivingEntity u) { return 72000; }

    @Override
    public UseAction getUseAction(ItemStack s) { return UseAction.BOW; }

    @Override
    public void onStoppedUsing(ItemStack s, World w, LivingEntity u, int restante) {
        if (!(w instanceof ServerWorld sw) || !(u instanceof ServerPlayerEntity p)) return;
        int segurou = getMaxUseTime(s, u) - restante;
        int nivel = segurou >= 45 ? 3 : segurou >= 18 ? 2 : 1;
        p.getItemCooldownManager().set(this, RECARGA[n]);
        if (n < 4) p.sendMessage(Text.literal("§cNível " + nivel), true);
        Fogo.usar(sw, p, n, nivel);
    }
}
