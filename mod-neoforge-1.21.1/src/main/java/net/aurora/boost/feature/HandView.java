package net.aurora.boost.feature;

import com.mojang.blaze3d.vertex.PoseStack;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.world.entity.HumanoidArm;

public final class HandView {
	private HandView() {
	}

	public static void apply(PoseStack ps, HumanoidArm arm) {
		AuroraConfig c = AuroraConfig.get();
		if (!c.handView) return;
		int side = arm == HumanoidArm.RIGHT ? 1 : -1;
		ps.translate(side * c.handX / 100F, c.handY / 100F, -c.handZ / 100F);
		float s = c.handScale / 100F;
		ps.scale(s, s, s);
	}
}
