# Generates one screen-effect file per strength level (100%..300% in steps of 5).
# Run from the project root: python3 scripts/make_effects.py
import json, os

OUT = "src/main/resources/assets/extremesaturation/post_effect"
os.makedirs(OUT, exist_ok=True)

for pct in range(100, 301, 5):
    effect = {
        "targets": {"swap": {}},
        "passes": [
            {
                "vertex_shader": "minecraft:core/screenquad",
                "fragment_shader": "extremesaturation:post/saturate",
                "inputs": [{"sampler_name": "In", "target": "minecraft:main"}],
                "output": "swap",
                "uniforms": {
                    "SaturationConfig": [
                        {"name": "Saturation", "type": "float", "value": pct / 100.0}
                    ]
                },
            },
            {
                "vertex_shader": "minecraft:core/screenquad",
                "fragment_shader": "minecraft:post/blit",
                "inputs": [{"sampler_name": "In", "target": "swap"}],
                "uniforms": {
                    "BlitConfig": [
                        {"name": "ColorModulate", "type": "vec4", "value": [1.0, 1.0, 1.0, 1.0]}
                    ]
                },
                "output": "minecraft:main",
            },
        ],
    }
    with open(os.path.join(OUT, f"saturation_{pct}.json"), "w") as f:
        json.dump(effect, f, indent=2)
        f.write("\n")
print("done")
