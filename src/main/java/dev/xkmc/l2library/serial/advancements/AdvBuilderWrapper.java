package dev.xkmc.l2library.serial.advancements;

import com.google.gson.JsonObject;
import net.minecraft.advancements.Advancement;

import java.util.List;

public class AdvBuilderWrapper extends Advancement {

	private final Advancement adv;
	private final List<IAdvBuilder> list;

	public AdvBuilderWrapper(Advancement adv, List<IAdvBuilder> list) {
		super(adv.getId(), adv.getParent(), adv.getDisplay(), adv.getRewards(), adv.getCriteria(),
				adv.getRequirements(), adv.sendsTelemetryEvent());
		this.adv = adv;
		this.list = list;
	}

	@Override
	public Builder deconstruct() {
		return adv.deconstruct();
	}

	// Forge let datagen rewrite the advancement JSON through a Builder subclass. Datagen is not part
	// of this port, so deconstruct() hands back the untouched parent builder.
}
