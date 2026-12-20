# Pip's animated artwork

Generated using the built-in image-generation tool, with the original `app/src/main/res/drawable-nodpi/pip.webp` as the character/style reference. No external runtime service is used.

## Shipped assets

- `app/src/main/res/drawable-nodpi/pip_greetings.png`: transparent 1536 × 1024 sheet, three columns and two rows. First row: three wave poses. Second row: hold, toss, and catch a coin.
- `app/src/main/res/drawable-nodpi/pip_adventures.png`: transparent 1254 × 1254 sheet, three columns and three rows. Receipt/pencil, magnifying glass, and goal flag sequences.

The PNG alpha channels are retained. The renderer crops equal cells directly, without stretching the entire sheet or a network dependency. The existing mood sheet is retained for concerned/alert states.

## Generation prompts

### Greetings and coin flip

Use the supplied picture ONLY as character identity and drawing style reference. Generate a NEW production game animation sprite sheet of Pip, the adorable brown otter with cream muzzle and belly, navy bandana and golden star. Transparent background, crisp outlined softly textured storybook illustration matching reference. EXACTLY THREE COLUMNS and TWO ROWS of equal square cells, SIX full-body sprites total, no grid lines, no captions or letters, no background. Each otter same scale, camera, fixed feet baseline and centered torso, generously padded to avoid cell crossing. Top row = THREE successive waving animation frames: frame1 warm smile right paw near cheek, frame2 same otter right paw raised HIGH palm out waving left, frame3 same otter paw swings right with happy closed-eye smile. Bottom row = THREE successive playful coin-flip animation frames: frame1 holding one gold coin on paw, frame2 tossing coin overhead and looking up excitedly, frame3 catching coin with a delighted wink. Actual limb and face changes, not merely moving whole character. Exact regular 3x2 grid, six independent cutout sprites, no props outside their cell. Keep character identical across frames. No speech bubbles; UI will render Hi! separately.

### Greetings refinement (final asset)

Edit this sprite sheet: REMOVE ALL the brown background, shadows, glows, atmospheric haze and vignettes to fully transparent alpha. Keep the SIX otters and their coin props, unchanged positions, size, details, and exact three-column two-row grid. This is a technical cutout sprite asset, not a scene. Empty pixels between and around characters must have ZERO alpha. Preserve all character artwork. In TOP RIGHT frame only, make the raised waving paw be on the LEFT side of the image like the first two frames (same paw across wave animation), keep the other paw at belly. No text, no backing, no checkerboard painted into image.

### Page activities

Create a NEW animation sprite sheet for mobile app, using reference ONLY for Pip's identity: cute brown otter, cream muzzle and belly, navy bandana with gold star, dark outline, soft textured storybook style. EXACT REGULAR GRID: THREE COLUMNS x THREE ROWS, nine independent full-body sprites centered in equal square cells. TRANSPARENT ALPHA BACKGROUND. NO brown/black/white backing, NO backdrop, NO glow, NO shadows, NO vignettes, NO scenery, NO grid lines, NO text. Empty space MUST be fully transparent. Same character scale and fixed feet baseline across every frame. Row1: receipt checking animation, frame1 holds small cream receipt and pencil, frame2 looks down pencil touching receipt, frame3 lifts pencil with satisfied closed-eye smile. Row2: detective animation, frame1 holds magnifying glass at chest, frame2 lifts magnifying glass over one eye making it huge, frame3 moves glass outward and winks. Row3: goal planting animation, frame1 holds little gold-star flag upright with both paws, frame2 leans forward planting flag beside feet, frame3 proudly raises free paw beside planted flag. Keep every body, prop and tail fully inside its own equal-size square cell with 10 percent transparent padding. Limbs and face genuinely move between frames. Nine clean cutout sprites in perfect 3x3 regular grid.

## Playback

Welcome: wave and say “Hi!”. Home: flip a coin. Transactions: check a receipt. Analytics: use a magnifying glass. Planning: plant a flag. Each performance has a quiet pause; occasional waves interrupt the page routine. Tapping the welcome/chat mascot plays a coin trick. Long-pressing the floating mascot replays its routine; its normal tap still opens chat. Chat activities follow existing loading, typing, completion and mood state.

Frame playback pauses when the host lifecycle stops and respects disabled system animations. Speech bubbles are localized in Arabic where the existing screen exposes its language. No finance, storage, navigation, or AI behavior is changed.
