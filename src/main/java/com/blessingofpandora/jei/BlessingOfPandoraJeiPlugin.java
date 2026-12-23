package com.blessingofpandora.jei;

import com.blessingofpandora.BlessingOfPandora;
import com.blessingofpandora.BlessingDefinitions;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import java.util.List;

@JeiPlugin
public class BlessingOfPandoraJeiPlugin implements IModPlugin
{
    private static final ResourceLocation UID =
            ResourceLocation.parse(BlessingOfPandora.MODID + ":jei_plugin");

    @Override
    public ResourceLocation getPluginUid()
    {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration)
    {
        registration.addRecipeCategories(new ReversalRecipeCategory(
                registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration)
    {
        // JEI's information recipes flatten Components during registration.
        // Our category resolves live text while it is displayed.
        registration.addRecipes(ReversalRecipeCategory.TYPE, List.of(BlessingDefinitions.values()));
    }
}
