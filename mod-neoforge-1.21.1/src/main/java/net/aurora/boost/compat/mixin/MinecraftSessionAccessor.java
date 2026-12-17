package net.aurora.boost.compat.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftSessionAccessor {
	@Accessor("authenticationService")
	YggdrasilAuthenticationService aurora$authService();

	@Mutable
	@Accessor("userApiService")
	void aurora$setUserApiService(UserApiService service);

	@Mutable
	@Accessor("profileKeyPairManager")
	void aurora$setProfileKeyPairManager(ProfileKeyPairManager manager);

	@Accessor("reportingContext")
	void aurora$setReportingContext(ReportingContext context);

	@Mutable
	@Accessor("profileFuture")
	void aurora$setProfileFuture(CompletableFuture<com.mojang.authlib.yggdrasil.ProfileResult> future);
}
