package de.paras.zockhilfe;

/** Wird per Mixin an den Render-State gedrueckter Items gehaengt, um die Groesse mitzugeben. */
public interface ParasScaled {
	float paras$getScale();
	void paras$setScale(float scale);
}
