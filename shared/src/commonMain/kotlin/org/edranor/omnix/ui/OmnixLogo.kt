package org.edranor.omnix.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import omnix.shared.generated.resources.Res
import omnix.shared.generated.resources.logo
import org.jetbrains.compose.resources.painterResource

/**
 * Returns the [Painter] for the official Omnix application logo.
 */
@Composable
fun omnixLogoPainter(): Painter = painterResource(Res.drawable.logo)
