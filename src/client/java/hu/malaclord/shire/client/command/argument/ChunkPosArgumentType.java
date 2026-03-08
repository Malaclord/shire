package hu.malaclord.shire.client.command.argument;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.ChunkPos;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ChunkPosArgumentType implements ArgumentType<ChunkPos> {
    private static final Collection<String> EXAMPLES = Arrays.asList("0 0", "1 -2");
    public static final SimpleCommandExceptionType INCOMPLETE_EXCEPTION = new SimpleCommandExceptionType(Text.translatable("argument.pos2d.incomplete"));

    public static ChunkPosArgumentType chunkPos() {
        return new ChunkPosArgumentType();
    }

    public static ChunkPos getChunkPos(CommandContext<?> context, String name) {
        return context.getArgument(name, ChunkPos.class);
    }

    @Override
    public ChunkPos parse(StringReader reader) throws CommandSyntaxException {
        int i = reader.getCursor();
        if (!reader.canRead()) {
            throw INCOMPLETE_EXCEPTION.createWithContext(reader);
        } else {
            int x = reader.readInt();
            if (reader.canRead() && reader.peek() == ' ') {
                reader.read();
                int z = reader.readInt();

                return new ChunkPos(x, z);
            } else {
                reader.setCursor(i);
                throw INCOMPLETE_EXCEPTION.createWithContext(reader);
            }
        }
    }

    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        if (context.getSource() instanceof FabricClientCommandSource) {
            var player = ((FabricClientCommandSource) context.getSource()).getPlayer();
            var chunk = player.getChunkPos();
            return CommandSource.suggestMatching(List.of(chunk.x + " " + chunk.z), builder);
        }

        return CommandSource.suggestMatching(List.of(), builder);
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }
}
