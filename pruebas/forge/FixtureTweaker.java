package taller.fixture;
import net.minecraftforge.fml.common.launcher.FMLServerTweaker;

/** Run the in-memory integration suite in the regular SRG-transformed class loader. */
public final class FixtureTweaker extends FMLServerTweaker {
 @Override public String getLaunchTarget(){return "obra.ForgeLab";}
}
