package com.realisticcamera.client.compat;

import com.realisticcamera.RealisticCamera;

import java.lang.reflect.Method;

/**
 * Cinematic Interactions (and its add-ons), Cinematic Belongings and the Hands-On mods (Diegesis), by reflection.
 *
 * <p>They place the camera themselves and draw their own moving hands, made for a view without a body. While one of
 * them is on screen Realistic Camera steps aside: your body (arms included) is not drawn and the camera is left where
 * they put it. Cinematic Interactions and Diegesis ask the same of First Person Model and Real Camera.</p>
 */
final class CinematicCompat {
    private static Question[] questions;

    private CinematicCompat() {
    }

    static boolean isPlaying() {
        lookUp();
        for (Question question : questions) {
            if (question.ask()) {
                return true;
            }
        }
        return false;
    }

    static boolean isAtHandsOnStation() {
        lookUp();
        return questions[1].ask();
    }

    static boolean isBagOpen() {
        lookUp();
        return questions[2].ask();
    }

    private static void lookUp() {
        if (questions == null) {
            questions = new Question[] {
                    // every station and add-on, from walking up to it until the camera is back
                    new Question("Cinematic Interactions", "dev.dyslexic.cinematic.client.Scene", "active"),
                    // the library of Hands-On Delight and the other Hands-On mods
                    new Question("Diegesis", "com.pockyl.diegesis.api.client.DiegesisClient", "isFocused"),
                    // bags, backpacks and chests in every style, from opening until all is put away
                    new Question("Cinematic Belongings", "com.cinematicbelongings.scene.PersonalScene", "active")
            };
        }
    }

    /** A static "is one of your scenes on screen" question to another mod, looked up once. */
    private static final class Question {
        private final String mod;
        private Method method;

        Question(String mod, String type, String name) {
            this.mod = mod;
            try {
                method = Class.forName(type).getMethod(name);
            } catch (ClassNotFoundException e) {
                method = null; // not installed
            } catch (Throwable t) {
                giveUp(t);
            }
        }

        boolean ask() {
            if (method == null) {
                return false;
            }
            try {
                return (Boolean) method.invoke(null);
            } catch (Throwable t) {
                giveUp(t);
                return false;
            }
        }

        private void giveUp(Throwable t) {
            method = null;
            RealisticCamera.LOGGER.warn("[RealisticCamera] {} was found but could not be read, so your body will stay "
                    + "visible in its scenes: {}", mod, t.toString());
        }
    }
}
