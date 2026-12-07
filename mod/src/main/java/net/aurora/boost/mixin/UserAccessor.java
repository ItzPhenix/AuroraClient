package net.aurora.boost.mixin;

import net.minecraft.client.User;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(User.class)
public interface UserAccessor {
	@Mutable
	@Accessor("accessToken")
	void aurora$setAccessToken(String token);

	@Mutable
	@Accessor("name")
	void aurora$setName(String name);

	@Mutable
	@Accessor("uuid")
	void aurora$setUuid(java.util.UUID uuid);
}
