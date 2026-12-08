package tschipp.carryon;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tschipp.carryon.common.config.CarryConfig;

public class Constants {

	public static final String MOD_ID = "carryon";
	public static final String MOD_NAME = "Carry On";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

	public static final CarryConfig.Common COMMON_CONFIG = new CarryConfig.Common();
	public static final CarryConfig.Client CLIENT_CONFIG = new CarryConfig.Client();

	public static final ResourceLocation PACKET_ID_KEY_PRESSED =  new ResourceLocation(Constants.MOD_ID, "key_pressed");
	public static final ResourceLocation PACKET_ID_START_RIDING =  new ResourceLocation(Constants.MOD_ID, "start_riding");
	public static final ResourceLocation PACKET_ID_SYNC_SCRIPTS =  new ResourceLocation(Constants.MOD_ID, "sync_scripts");

	// Carry Escape minigame packets
	public static final ResourceLocation PACKET_ID_ESCAPE_RESULT =  new ResourceLocation(Constants.MOD_ID, "escape_result");
	public static final ResourceLocation PACKET_ID_ESCAPE_SET_SETTINGS =  new ResourceLocation(Constants.MOD_ID, "escape_set_settings");
	public static final ResourceLocation PACKET_ID_ESCAPE_MINIGAME =  new ResourceLocation(Constants.MOD_ID, "escape_minigame");
	public static final ResourceLocation PACKET_ID_ESCAPE_VIGNETTE =  new ResourceLocation(Constants.MOD_ID, "escape_vignette");
	public static final ResourceLocation PACKET_ID_ESCAPE_SETTINGS_SYNC =  new ResourceLocation(Constants.MOD_ID, "escape_settings_sync");

}