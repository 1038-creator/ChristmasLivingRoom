# 雪人管家的圣诞客厅

Christmas living-room Stage app for PICO Spatial SDK 6.3.4.

## What it does

Opens a full virtual living room (`StageStyle.Full`) with a sofa, table, window, a Christmas tree slightly in front of the room center, a snowman to the tree's right, warm and cool lights, and falling snow. Interaction is not implemented yet.

## Why this structure

The stage template hosts an immersive room. The scene is code-owned under `SpatialView` so it runs without Spatial Editor. Furniture, the stand-in tree, and the stand-in snowman are shared primitive meshes. If these files exist, they replace the stand-ins:

- `app/src/main/assets/models/christmas_tree.glb`
- `app/src/main/assets/models/snowman.glb`
- `app/src/main/assets/models/bauble_red.glb`
- `app/src/main/assets/models/bauble_gold.glb`
- `app/src/main/assets/models/gift_box.glb`

## Key files

- `app/src/main/java/com/example/snowmanbutler/pa7c3e91b/Main.kt` — `DefaultStage` and `PicoTheme`
- `app/src/main/java/com/example/snowmanbutler/pa7c3e91b/content/HomeStage.kt` — scene entry
- `app/src/main/java/com/example/snowmanbutler/pa7c3e91b/content/ChristmasLivingRoom.kt` — room, lights, snow, model loading
- `app/src/main/AndroidManifest.xml` — stage id `YourStage`, style Full

Temporary demo application id: `com.example.snowmanbutler.pa7c3e91b`. Changing it installs a different app.

## SDK capabilities in use

`SpatialView`, `Entity`, `TransformComponent`, `ModelComponent`, `MeshResource`, `PhysicallyBasedMaterial`, `UnlitMaterial`, `PointLightComponent`, `ParticleComponent`, `Entity.loadSuspend`.

## UI rule

All 2D UI must use SpatialUI and `PicoTheme`. Do not add Material or Material3.

## Build and run

```bash
./gradlew assembleDebug
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --replace --device <id>
pico-cli app launch com.example.snowmanbutler.pa7c3e91b --device <id>
```

## Next steps

Replace procedural tree, snowman, and decorations with generated models, then add snowman interaction.

<!-- pico-cli:plugin-context:pico-spatial-agentic-tools:start -->
## Plugin Context

### Spatial Accessibility Runtime Fast Path

For gameplay or a business goal, load the `spatial-accessibility` Skill directly.
Reject requests requiring real-time reactions before code, device queries or dispatch.
Unknown scenes fail closed. A supplied source-proven static initial state uses one goal
call without an extra setup query; cosmetic NPC movement alone does not reject the task.

For a clear single action, when project instructions already declare the CLI entry, device,
package, target and action arguments, use this fast path:
- execute exactly one declared `interact act` command, one `interact route` command for a
  Contract-declared cross-surface target, or one `interact batch` command for multiple
  ordered actions;
- do not read additional plugin context, invoke a Skill, inspect source, query first, call
  `--help`, or repeat a performed mutation;
- use `--action <string-key>` and `--arguments '<json-object>'`; never use `--args`,
  `--key`, or put JSON after `--action`;
- append `--refresh never --compact --format json` for local transform actions;
- return dispatch results separately from application goal completion; `performed` is not
  completion evidence.

Exact single-action shape:

```bash
pico-cli interact act --device <serial> --package <package> \
  --semantic-id <semantic-id> --action <string-key> \
  --arguments '<json-object>' --refresh never --compact --format json
```

Exact cross-surface shape:

```bash
pico-cli interact route --device <serial> --project <app-project> \
  --component <contract-id> --action <string-key> \
  --arguments '<json-object>' --compact --format json
```

For development, authoring, audit, unknown targets or arguments, ambiguity, or runtime failure, read `./PICO-SPATIAL-AGENTIC-TOOLS.AGENTS.md` for the full PICO Spatial plugin guidance.
<!-- pico-cli:plugin-context:pico-spatial-agentic-tools:end -->
