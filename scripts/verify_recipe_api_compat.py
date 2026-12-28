#!/usr/bin/env python3
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")

def require(condition: bool, message: str) -> None:
    if not condition:
        raise SystemExit(message)

setup = read("src/main/java/io/taraxacum/finaltech/setup/SetupUtil.java")
recipe = read("src/main/java/io/taraxacum/finaltech/util/RecipeUtil.java")
manual = read("src/main/java/io/taraxacum/finaltech/core/item/machine/manual/craft/ManualCraftingTable.java")
compat = read("src/main/java/io/taraxacum/libs/slimefun/compat/LegacyRecipeApiCompat.java")

require("getDisplayRecipes(" not in setup,
        "Ticker setup must not render guide recipes")
require('"valid-item-seed"' not in setup,
        "Ticker setup must leave the saved item validation seed alone")

require(".getInputMaterial()" not in recipe,
        "RecipeUtil must not use deprecated GoldPan#getInputMaterial")
require("LegacyRecipeApiCompat.getPrimaryGoldPanInput" in recipe,
        "RecipeUtil must preserve GoldPan representative-input behavior through the compatibility helper")

require(".getIngredientMap()" not in manual and ".getIngredientList()" not in manual,
        "ManualCraftingTable must not use deprecated Bukkit ingredient APIs")
require(manual.count(".getChoiceMap()") == 1 and manual.count(".getChoiceList()") == 1,
        "ManualCraftingTable must read each Bukkit recipe-choice collection exactly once")
require("LegacyRecipeApiCompat.getRepresentativeIngredient" in manual,
        "ManualCraftingTable must preserve representative ingredient behavior")

for marker in (
    "goldPan.getInputMaterials()",
    "Material.SOUL_SAND",
    "Material.GRAVEL",
    "RecipeChoice.MaterialChoice",
    "RecipeChoice.ExactChoice",
    'RecipeChoice.class.getMethod("getItemStack")',
    "Method REPRESENTATIVE_ITEM_METHOD",
):
    require(marker in compat, f"recipe compatibility helper is missing: {marker}")

require(".getItemStack()" not in compat,
        "recipe compatibility helper must not directly link to deprecated RecipeChoice#getItemStack")
require('@SuppressWarnings("deprecation")' not in compat,
        "recipe compatibility helper must not require a deprecation suppression")

print("FinalTECH recipe API compatibility boundary: PASS")
