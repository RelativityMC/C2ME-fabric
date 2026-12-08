package com.ishland.c2me.gradle;

import net.fabricmc.loom.configuration.providers.minecraft.library.Library;
import net.fabricmc.loom.configuration.providers.minecraft.library.LibraryContext;
import net.fabricmc.loom.configuration.providers.minecraft.library.LibraryProcessor;
import net.fabricmc.loom.configuration.providers.minecraft.library.LibraryProcessorManager;
import net.fabricmc.loom.util.Platform;

import java.util.function.Consumer;
import java.util.function.Predicate;

public class ForceUpstreamLWJGLProcessor extends LibraryProcessor {

    public static LibraryProcessorManager.LibraryProcessorFactory FACTORY = ForceUpstreamLWJGLProcessor::new;

    public ForceUpstreamLWJGLProcessor(Platform platform, LibraryContext context) {
        super(platform, context);
    }

    @Override
    public ApplicationResult getApplicationResult() {
        return ApplicationResult.MUST_APPLY;
    }

    @Override
    public Predicate<Library> apply(Consumer<Library> dependencyConsumer) {
        return library -> {
            if ("org.lwjgl".equals(library.group())) {
                int mojangIndex = library.version().indexOf("-mojang");
                if (mojangIndex != -1) {
                    dependencyConsumer.accept(new Library(library.group(), library.name(), library.version().substring(0, mojangIndex), library.classifier(), library.target()));
                    return false;
                } else {
                    return true;
                }
            }

            return true;
        };
    }
}
