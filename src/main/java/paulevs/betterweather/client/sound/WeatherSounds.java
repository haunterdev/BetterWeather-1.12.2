package paulevs.betterweather.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import paulevs.betterweather.BWSounds;
import paulevs.betterweather.api.WeatherAPI;

@SideOnly(Side.CLIENT)
public class WeatherSounds {
    private static RainLoopSound currentSound;

    /**
     * Call each client tick. Starts or maintains the looping rain sound based on
     * current rain density at the player position. Safe to call repeatedly.
     */
    public static void updateSound() {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        EntityPlayer player = mc.player;

        if (world == null || player == null) {
            stop();
            return;
        }

        float density = getDensity(world, player);

        if (currentSound != null && currentSound.isDonePlaying()) {
            currentSound = null;
        }

        if (density > 0.0F) {
            if (currentSound == null) {
                currentSound = new RainLoopSound(world, player, density);
                mc.getSoundHandler().playSound(currentSound);
            }
        } else {
            stop();
        }
    }

    /**
     * Immediately stop the rain loop. Safe to call when no sound is playing.
     */
    public static void stop() {
        if (currentSound != null) {
            currentSound.markDone();
            currentSound = null;
        }
    }

    private static class RainLoopSound extends MovingSound {
        void markDone() {
            this.donePlaying = true;
        }

        // The sound engine skips a sound whose volume is 0 when it starts, so the loop starts at the
        // volume and pitch of the rain around the player.
        private RainLoopSound(World world, EntityPlayer player, float density) {
            super(BWSounds.RAIN, SoundCategory.WEATHER);
            this.repeat = true;
            this.attenuationType = AttenuationType.NONE;
            this.follow(world, player, density);
        }

        @Override
        public void update() {
            Minecraft mc = Minecraft.getMinecraft();
            World world = mc.world;
            EntityPlayer player = mc.player;

            if (world == null || player == null) {
                this.donePlaying = true;
                return;
            }

            float density = getDensity(world, player);

            if (density <= 0.0F) {
                this.donePlaying = true;
                return;
            }

            this.follow(world, player, density);
        }

        private void follow(World world, EntityPlayer player, float density) {
            this.xPosF = (float) player.posX;
            this.yPosF = (float) player.posY;
            this.zPosF = (float) player.posZ;
            this.volume = density * 0.5F;

            // Eye height, so a head above the water hears open rain and a head under it hears it
            // muffled, the same as under a roof.
            boolean underRoof = player.posY + player.getEyeHeight() < WeatherAPI.getRainHeight(
                world, MathHelper.floor(player.posX), MathHelper.floor(player.posZ));
            this.pitch = underRoof ? 0.25F : 1.0F;
        }
    }

    private static float getDensity(World world, EntityPlayer player) {
        double y = WeatherAPI.getRainSampleY(world, player.posX, player.posY, player.posZ);
        return WeatherAPI.getRainDensity(world, player.posX, y, player.posZ, false);
    }
}
