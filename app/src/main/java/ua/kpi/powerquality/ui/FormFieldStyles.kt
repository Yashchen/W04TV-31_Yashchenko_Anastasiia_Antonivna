package ua.kpi.powerquality.ui

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Єдиний стиль полів введення: білий фон і чорний текст,
 * щоб введені значення добре читалися у темній темі застосунку.
 */
@Composable
fun blackFormFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.Black,
    unfocusedTextColor = Color.Black,
    disabledTextColor = Color.DarkGray,
    errorTextColor = Color.Black,
    cursorColor = Color.Black,
    errorCursorColor = Color.Red,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    disabledContainerColor = Color(0xFFF0F0F0),
    errorContainerColor = Color.White,
    focusedLabelColor = Color.DarkGray,
    unfocusedLabelColor = Color.DarkGray,
    disabledLabelColor = Color.Gray,
    errorLabelColor = Color.Red,
    focusedSupportingTextColor = Color.DarkGray,
    unfocusedSupportingTextColor = Color.DarkGray,
    disabledSupportingTextColor = Color.Gray,
    errorSupportingTextColor = Color.Red,
    focusedBorderColor = Color(0xFF263238),
    unfocusedBorderColor = Color(0xFF757575),
    disabledBorderColor = Color(0xFFBDBDBD),
    errorBorderColor = Color.Red
)
