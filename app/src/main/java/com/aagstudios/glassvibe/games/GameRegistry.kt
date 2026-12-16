package com.aagstudios.glassvibe.games

import androidx.compose.ui.graphics.Color

object GameRegistry {

    val allGames: List<GameDefinition> = listOf(
        // ============================================================
        // SECTION 1: CLASSIC & BRAIN ARCADE (12 playable games)
        // ============================================================
        GameDefinition(
            id = "game_2048",
            title = "2048 Glass",
            subtitle = "Slide & merge frosted number tiles to reach 2048",
            categoryBadge = "Logic",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFFA7A7A7),
            secondaryAccent = Color(0xFFA9A9A9),
            instructions = "Swipe in any direction (or use the pad below) to slide all tiles. Matching numbers merge into their sum. Reach 2048 or keep going for a high score!",
            supportsDifficulty = true,
            isFeatured = true
        ),
        GameDefinition(
            id = "game_memory",
            title = "Memory Match",
            subtitle = "Flip crystal cards & pair glowing cosmic glyphs",
            categoryBadge = "Memory",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFFA0A0A0),
            secondaryAccent = Color(0xFFA1A1A1),
            instructions = "Tap two frosted cards to reveal their symbols. Match all pairs in the fewest moves and keep a streak going for bonus points.",
            supportsDifficulty = true,
            isFeatured = true
        ),
        GameDefinition(
            id = "game_sliding",
            title = "Sliding Puzzle",
            subtitle = "Reorder numbered glass tiles into sequence",
            categoryBadge = "Puzzle",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFF9C9C9C),
            secondaryAccent = Color(0xFF757575),
            instructions = "Tap any tile adjacent to the empty slot to slide it. Arrange numbers 1 through N in order from top-left to bottom-right.",
            supportsDifficulty = true
        ),
        GameDefinition(
            id = "game_tictactoe",
            title = "Tic-Tac-Toe",
            subtitle = "Beat adaptive Neon AI or challenge a friend",
            categoryBadge = "Strategy",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFFA1A1A1),
            secondaryAccent = Color(0xFF797979),
            instructions = "Align 3 X or O marks horizontally, vertically, or diagonally. Switch between Smart AI difficulty or Pass & Play 2-Player mode.",
            supportsDifficulty = true
        ),
        GameDefinition(
            id = "game_reaction",
            title = "Reaction Test",
            subtitle = "Measure millisecond reflex speed across 5 rounds",
            categoryBadge = "Reflex",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFF808080),
            secondaryAccent = Color(0xFF9C9C9C),
            instructions = "Wait until the crimson chamber turns emerald GO, then tap as fast as possible! Complete 5 rounds for your average ms rating.",
            supportsDifficulty = false
        ),
        GameDefinition(
            id = "game_colormatch",
            title = "Color Match",
            subtitle = "Fast Stroop test: match the word to its ink tint",
            categoryBadge = "Speed",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFF797979),
            secondaryAccent = Color(0xFFBFBFBF),
            instructions = "Check whether the written color name matches the actual color tint shown on screen. Answer quickly before the timer runs out!",
            supportsDifficulty = true
        ),
        GameDefinition(
            id = "game_bubblepop",
            title = "Bubble Pop",
            subtitle = "Pop rising glass bubbles & build chain combos",
            categoryBadge = "Relax & Action",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFFA1A1A1),
            secondaryAccent = Color(0xFFA1A1A1),
            instructions = "Tap floating bubbles before they drift off screen. Golden orbs award bonus points and clock spheres grant extra seconds!",
            supportsDifficulty = true,
            isFeatured = true
        ),
        GameDefinition(
            id = "game_sudoku",
            title = "Sudoku Mini",
            subtitle = "Fill the grid without repeating row, column or box",
            categoryBadge = "Daily Brain",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFF757575),
            secondaryAccent = Color(0xFF9C9C9C),
            instructions = "Select an empty cell and tap a digit so every row, column, and shaded box contains each number exactly once.",
            supportsDifficulty = true,
            supportsDailyChallenge = true
        ),
        GameDefinition(
            id = "game_word",
            title = "Word Puzzle",
            subtitle = "Crack the hidden 5-letter word in 6 tries",
            categoryBadge = "Daily Word",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFF808080),
            secondaryAccent = Color(0xFFA0A0A0),
            instructions = "Guess the 5-letter word using the glass keyboard. Green = right spot, Amber = wrong spot, Slate = not in word.",
            supportsDifficulty = false,
            supportsDailyChallenge = true
        ),
        GameDefinition(
            id = "game_blocks",
            title = "Block Puzzle",
            subtitle = "Place geometric crystal blocks to clear rows & columns",
            categoryBadge = "Arcade",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFF7C7C7C),
            secondaryAccent = Color(0xFF858585),
            instructions = "Select one of the 3 frosted pieces below, then tap an 8×8 board cell to place it. Complete full rows or columns to clear space!",
            supportsDifficulty = false
        ),
        GameDefinition(
            id = "game_pipes",
            title = "Pipe Connect",
            subtitle = "Rotate glass conduits to channel flow to the drain",
            categoryBadge = "Logic",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFF858585),
            secondaryAccent = Color(0xFF9D9D9D),
            instructions = "Tap pipe tiles to rotate them 90° until an unbroken turquoise flow connects the top-left Intake to the bottom-right Drain.",
            supportsDifficulty = true,
            supportsLevels = true
        ),
        GameDefinition(
            id = "game_nummerge",
            title = "Number Merge",
            subtitle = "Tap matching neighbor groups to level up tiles",
            categoryBadge = "Arcade",
            section = GameSection.ARCADE,
            primaryAccent = Color(0xFFA9A9A9),
            secondaryAccent = Color(0xFFA7A7A7),
            instructions = "Tap any cluster of 2 or more connected identical numbers to merge them into the next tier (+1) and cascade new tiles.",
            supportsDifficulty = true
        ),

        // ============================================================
        // SECTION 2: AQUA ARCADE (10 liquid/water physics games)
        // ============================================================
        GameDefinition(
            id = "aqua_water_sort",
            title = "Water Sort Challenge",
            subtitle = "Separate vibrant colored layers into pure glass tubes",
            categoryBadge = "Fluid Logic",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFF9C9C9C),
            secondaryAccent = Color(0xFF808080),
            instructions = "Tap a tube to pick up its top color, then tap another tube with matching top color or empty space to pour.",
            supportsDifficulty = false,
            supportsLevels = true,
            isFeatured = true
        ),
        GameDefinition(
            id = "aqua_liquid_pour",
            title = "Liquid Pour",
            subtitle = "Measure exact target liters using 3 crystal flasks",
            categoryBadge = "Water Riddle",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFFA1A1A1),
            secondaryAccent = Color(0xFF757575),
            instructions = "Fill, empty, or transfer water between the 3 flasks until any vessel holds the exact target liter measurement.",
            supportsDifficulty = false,
            supportsLevels = true
        ),
        GameDefinition(
            id = "aqua_fill_glass",
            title = "Fill The Glass",
            subtitle = "Draw glass ramps to guide falling water droplets home",
            categoryBadge = "Physics",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFF858585),
            secondaryAccent = Color(0xFF9C9C9C),
            instructions = "Drag across the screen to sketch frosted ramps, then press POUR FLOW to bounce water drops around hazards into the cup!",
            supportsDifficulty = false,
            supportsLevels = true,
            isFeatured = true
        ),
        GameDefinition(
            id = "aqua_color_mix",
            title = "Color Mixing Lab",
            subtitle = "Blend Cyan, Magenta, Yellow & Clear drops to match tint",
            categoryBadge = "Alchemy",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFFA1A1A1),
            secondaryAccent = Color(0xFFA1A1A1),
            instructions = "Add pigmented drops to your mixing beaker until the fluid matches the target swatch by 88% or higher, then tap MIX & TEST!",
            supportsDifficulty = true,
            supportsLevels = true
        ),
        GameDefinition(
            id = "aqua_water_ripple",
            title = "Water Ripple",
            subtitle = "Create harmonic waves to resonate with floating lotus rings",
            categoryBadge = "Zen Wave",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFFC3C3C3),
            secondaryAccent = Color(0xFFA0A0A0),
            instructions = "Tap the tranquil pool to emit expanding wave crests. Trigger all glowing lotus targets cleanly within your ripple budget!",
            supportsDifficulty = false,
            supportsLevels = true
        ),
        GameDefinition(
            id = "aqua_ball_maze",
            title = "Floating Ball Maze",
            subtitle = "Tilt your phone or steer the buoyant orb to the vortex",
            categoryBadge = "Tilt Physics",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFF9D9D9D),
            secondaryAccent = Color(0xFFA1A1A1),
            instructions = "Tilt your phone (or use the on-screen touch pad) to glide the floating pearl through water channels to the exit vortex while avoiding coral mines.",
            supportsDifficulty = false,
            supportsLevels = true,
            usesSensors = true,
            isFeatured = true
        ),
        GameDefinition(
            id = "aqua_liquid_balance",
            title = "Liquid Balance",
            subtitle = "Tune manifold valves so all 4 columns settle in equilibrium",
            categoryBadge = "Hydraulics",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFF9C9C9C),
            secondaryAccent = Color(0xFFBFBFBF),
            instructions = "Tap valve buttons between adjacent columns to equalize fluid levels, or pump pressure until all 4 tanks sit inside the emerald zone.",
            supportsDifficulty = false,
            supportsLevels = true
        ),
        GameDefinition(
            id = "aqua_bubble_escape",
            title = "Bubble Escape",
            subtitle = "Steer an ascending air bubble past coral barriers",
            categoryBadge = "Arcade Flow",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFFA1A1A1),
            secondaryAccent = Color(0xFF9D9D9D),
            instructions = "Tap left/right or tilt your phone to weave your rising bubble through shifting glass gates and collect glowing oxygen pearls!",
            supportsDifficulty = true,
            usesSensors = true
        ),
        GameDefinition(
            id = "aqua_sort_layers",
            title = "Aqua Sort",
            subtitle = "Catch falling droplets into matching colored flasks",
            categoryBadge = "Reflex Sort",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFF808080),
            secondaryAccent = Color(0xFF828282),
            instructions = "Tap Left/Right or tap any of the 4 colored flasks below to align the matching beaker beneath each falling aqua droplet!",
            supportsDifficulty = true
        ),
        GameDefinition(
            id = "aqua_perfect_pour",
            title = "Perfect Pour",
            subtitle = "Hold to pour sloshing liquid & stop right in the gold band",
            categoryBadge = "Precision",
            section = GameSection.AQUA_ARCADE,
            primaryAccent = Color(0xFF9C9C9C),
            secondaryAccent = Color(0xFFA7A7A7),
            instructions = "Press and HOLD the Pour button as the fluid rises inside the shaped vessel. Release cleanly inside the target band without spilling!",
            supportsDifficulty = false,
            supportsLevels = true,
            isFeatured = true
        )
    )

    val arcadeGames: List<GameDefinition> = allGames.filter { it.section == GameSection.ARCADE }
    val aquaGames: List<GameDefinition> = allGames.filter { it.section == GameSection.AQUA_ARCADE }

    fun findById(id: String): GameDefinition? = allGames.find { it.id == id }

    fun featuredGames(): List<GameDefinition> = allGames.filter { it.isFeatured }
}
