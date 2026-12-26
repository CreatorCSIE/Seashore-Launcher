package com.seashore.launcher.game.account.wardrobe

import com.seashore.petlib.ArmModel

/**
 * 皮肤模型类型到 PetLib 臂型的映射
 */
fun SkinModelType.toArmModel(): ArmModel? = when (this) {
    SkinModelType.STEVE -> ArmModel.Classic
    SkinModelType.ALEX -> ArmModel.Slim
    SkinModelType.NONE -> null
}