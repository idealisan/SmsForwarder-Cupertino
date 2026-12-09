@file:OptIn(io.github.robinpcrd.cupertino.ExperimentalCupertinoApi::class)

package cn.ppps.forwarder.core

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.text.Html
import android.text.InputType
import android.text.method.PasswordTransformationMethod
import android.text.method.TransformationMethod
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.RelativeLayout
import android.widget.TableLayout
import android.widget.TextView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.recyclerview.widget.RecyclerView
import cn.ppps.forwarder.R
import com.xuexiang.xui.widget.actionbar.TitleBar
import com.xuexiang.xui.widget.button.ButtonView
import com.xuexiang.xui.widget.button.SmoothCheckBox
import com.xuexiang.xui.widget.edittext.materialedittext.MaterialEditText
import com.xuexiang.xui.widget.picker.XRangeSlider
import com.xuexiang.xui.widget.picker.XSeekBar
import com.xuexiang.xui.widget.spinner.materialspinner.MaterialSpinner
import com.xuexiang.xui.widget.textview.supertextview.SuperButton
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonDefaults
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoCheckBox
import io.github.robinpcrd.cupertino.CupertinoDropdownMenu
import io.github.robinpcrd.cupertino.CupertinoIcon
import io.github.robinpcrd.cupertino.CupertinoMenuScope
import io.github.robinpcrd.cupertino.CupertinoRangeSlider
import io.github.robinpcrd.cupertino.CupertinoSlider
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.CupertinoTextField
import io.github.robinpcrd.cupertino.MenuPickerAction
import io.github.robinpcrd.cupertino.icons.CupertinoIcons
import io.github.robinpcrd.cupertino.icons.outlined.XmarkCircle
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import kotlin.math.roundToInt

/**
 * 将现有 XUI 页面中的通用控件映射为 compose-cupertino 控件。
 *
 * 页面业务代码仍然操作原始 View，本类只替换显示层，并通过状态同步保留原有
 * 数据绑定、点击事件、显隐控制和 XAOP 防连点逻辑。复杂内容（列表、网页、
 * Markdown、代码编辑器等）继续使用原有组件承载。
 */
object CupertinoUi {

    private val groupedBackground = Color.rgb(242, 242, 247)
    private val systemBackground = Color.WHITE
    private val labelColor = Color.rgb(28, 28, 30)
    private val secondaryLabelColor = Color.rgb(99, 99, 102)
    private val errorColor = Color.rgb(255, 59, 48)

    @JvmStatic
    fun setOnFocusChangeListener(view: View, listener: View.OnFocusChangeListener) {
        view.setTag(R.id.cupertino_focus_listener, listener)
        view.onFocusChangeListener = listener
    }

    /**
     * 将业务代码对原 EditText 的焦点请求转交给对应的 Compose 输入框。
     * @return 是否已找到并处理 Compose 输入框
     */
    @JvmStatic
    fun requestFocus(view: View): Boolean {
        val state = view.getTag(R.id.cupertino_widget_state) as? CupertinoWidgetState
            ?: return false
        return try {
            if (!state.focusRequester.requestFocus()) {
                // 首次组合或布局尚未完成时，等下一帧再请求一次焦点。
                view.post {
                    try {
                        state.focusRequester.requestFocus()
                    } catch (_: Exception) {
                        // 视图已脱离组合时忽略。
                    }
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 在原 EditText 当前光标处插入文本，并同步更新 Compose 输入框状态。
     * @return 是否已找到对应的 Compose 输入框
     */
    @JvmStatic
    fun insertTextAtCursor(editText: EditText, str: String): Boolean {
        val state = editText.getTag(R.id.cupertino_widget_state) as? CupertinoWidgetState
            ?: return false
        val editable = editText.text ?: return false
        val textLength = editable.length
        var selectionStart = editText.selectionStart
        var selectionEnd = editText.selectionEnd
        if (selectionStart < 0 || selectionStart > textLength) {
            selectionStart = textLength
        }
        if (selectionEnd < 0 || selectionEnd > textLength) {
            selectionEnd = textLength
        }
        if (selectionStart > selectionEnd) {
            val temp = selectionStart
            selectionStart = selectionEnd
            selectionEnd = temp
        }
        editable.replace(selectionStart, selectionEnd, str)
        val newCursor = (selectionStart + str.length).coerceAtMost(editable.length)
        editText.setSelection(newCursor)
        state.text = editable.toString()
        state.selectionStart = newCursor
        state.selectionEnd = newCursor
        state.composition = null
        requestFocus(editText)
        return true
    }

    @JvmStatic
    @JvmOverloads
    fun install(
        root: View,
        pageRoot: Boolean = true,
        excludedViewIds: IntArray = intArrayOf(),
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            root.post { install(root, pageRoot, excludedViewIds) }
            return
        }
        if (root.getTag(R.id.cupertino_replaced) == true) return
        val firstInstall = root.getTag(R.id.cupertino_installed) != true
        root.setTag(R.id.cupertino_installed, true)

        if (root is ComposeView) return
        if (root is TitleBar) {
            styleTitleBar(root)
            return
        }
        if (root !is ViewGroup) return

        if (pageRoot && firstInstall) {
            root.setBackgroundColor(groupedBackground)
        }
        transformChildren(root, excludedViewIds)
    }

    private fun transformChildren(parent: ViewGroup, excludedViewIds: IntArray) {
        if (parent is ComposeView || parent is RecyclerView) return
        if (shouldSkipView(parent)) return

        val children = ArrayList<View>(parent.childCount)
        for (index in 0 until parent.childCount) {
            children.add(parent.getChildAt(index))
        }
        for (child in children) {
            if (child.parent !== parent) continue
            if (child is ComposeView) continue
            if (child.id != View.NO_ID && excludedViewIds.contains(child.id)) continue
            // CodeView 等复杂控件本身也可能是 EditText/ViewGroup 子类，必须在
            // 进入类型分发前整体跳过，不能只跳过其容器递归。
            if (shouldSkipView(child)) continue
            if (child.getTag(R.id.cupertino_replaced) == true) {
                syncReplacement(child)
                continue
            }
            when (child) {
                is TitleBar -> styleTitleBar(child)
                is MaterialSpinner -> replaceSpinner(parent, child)
                is XSeekBar -> replaceSeekBar(parent, child)
                is XRangeSlider -> replaceRangeSlider(parent, child)
                is SmoothCheckBox -> replaceSmoothCheckBox(parent, child)
                is EditText -> replaceEditText(parent, child)
                is RadioButton -> replaceRadioButton(parent, child)
                is CheckBox -> replaceCheckBox(parent, child)
                is CompoundButton -> replaceCompoundButton(parent, child)
                is Button -> replaceButton(parent, child)
                is ButtonView -> replaceButton(parent, child)
                is SuperButton -> replaceButton(parent, child)
                is TextView -> replaceTextView(parent, child)
                is ViewGroup -> {
                    if (!shouldSkipView(child)) {
                        transformChildren(child, excludedViewIds)
                    }
                }
            }
        }
    }

    private fun shouldSkipView(view: View): Boolean {
        val name = view.javaClass.name
        return name == "com.xuexiang.xui.widget.searchview.MaterialSearchView" ||
                name == "com.xuexiang.xui.widget.spinner.editspinner.EditSpinner" ||
                name == "com.xuexiang.xui.widget.flowlayout.FlowTagLayout" ||
                name == "com.xuexiang.xui.widget.tabbar.EasyIndicator" ||
                name == "com.xuexiang.xui.widget.grouplist.XUIGroupListView" ||
                name == "com.xuexiang.xui.widget.textview.supertextview.SuperTextView" ||
                name == "com.google.android.material.tabs.TabLayout" ||
                name == "com.amrdeveloper.codeview.CodeView" ||
                name == "br.tiagohm.markdownview.MarkdownView" ||
                name == "cn.ppps.forwarder.core.webview.LollipopFixedWebView"
    }

    private fun replaceTextView(parent: ViewGroup, original: TextView) {
        if (original.text.isNullOrEmpty() && !original.isClickable) {
            // 空文本可能是后续动态写入的标签，仍需接入状态同步；但保留带图标
            // 或背景的装饰性 TextView，避免丢失原有绘制内容。
            val hasDrawable = original.compoundDrawables.any { it != null } ||
                    original.compoundDrawablesRelative.any { it != null }
            if (hasDrawable || original.background != null) return
        }
        if (original.isClickable && original.background != null) {
            replaceButton(parent, original)
            return
        }
        val state = CupertinoWidgetState().apply {
            captureText(original)
        }
        replace(parent, original, state) { widgetState, modifier ->
            CupertinoLabel(original, widgetState, modifier)
        }
    }

    private fun replaceButton(parent: ViewGroup, original: TextView) {
        if (original.text.isNullOrBlank()) return
        val state = CupertinoWidgetState().apply {
            captureText(original)
        }
        replace(parent, original, state) { widgetState, modifier ->
            CupertinoButtonContent(original, widgetState, modifier)
        }
    }

    private fun editTextHint(original: EditText): String? {
        return when (original) {
            is MaterialEditText -> original.floatingLabelText?.toString()
                ?: original.hint?.toString()

            else -> original.hint?.toString()
        }
    }

    private fun editTextPassword(original: EditText): Boolean {
        val variation = original.inputType and InputType.TYPE_MASK_VARIATION
        return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD ||
                original.transformationMethod is PasswordTransformationMethod ||
                original is MaterialEditText && original.isShowPasswordButton
    }

    private fun editTextShowClearButton(original: EditText): Boolean {
        return original is MaterialEditText && original.isShowClearButton
    }

    private fun editTextShowPasswordButton(original: EditText): Boolean {
        return original is MaterialEditText && original.isShowPasswordButton
    }

    private fun replaceEditText(parent: ViewGroup, original: EditText) {
        val state = CupertinoWidgetState().apply {
            text = original.text?.toString().orEmpty()
            enabled = original.isEnabled
            inputType = original.inputType
            singleLine = original.maxLines == 1
            maxLines = original.maxLines
            hint = editTextHint(original)
            password = editTextPassword(original)
            passwordVisible = original.transformationMethod == null
            passwordTransformation = original.transformationMethod
            showClearButton = editTextShowClearButton(original)
            showPasswordButton = editTextShowPasswordButton(original)
            error = original.error?.toString()
            captureSelection(original)
        }
        replace(parent, original, state) { widgetState, modifier ->
            CupertinoTextFieldContent(original, widgetState, modifier)
        }
    }

    private fun replaceCompoundButton(parent: ViewGroup, original: CompoundButton) {
        val state = CupertinoWidgetState().apply {
            captureText(original)
            checked = original.isChecked
        }
        replace(parent, original, state) { widgetState, modifier ->
            if (original.text.isNullOrBlank()) {
                CupertinoSwitch(
                    checked = widgetState.checked,
                    onCheckedChange = {
                        original.performClick()
                        widgetState.checked = original.isChecked
                    },
                    modifier = modifier,
                    enabled = widgetState.enabled
                )
            } else {
                Row(
                    modifier = modifier.clickable(enabled = widgetState.enabled) {
                        original.performClick()
                        widgetState.checked = original.isChecked
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CupertinoSwitch(
                        checked = widgetState.checked,
                        onCheckedChange = {
                            original.performClick()
                            widgetState.checked = original.isChecked
                        },
                        enabled = widgetState.enabled
                    )
                    CupertinoText(
                        text = widgetState.text,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }

    private fun replaceCheckBox(parent: ViewGroup, original: CheckBox) {
        val state = CupertinoWidgetState().apply {
            captureText(original)
            checked = original.isChecked
        }
        replace(parent, original, state) { widgetState, modifier ->
            Row(
                modifier = modifier.clickable(enabled = widgetState.enabled) {
                    original.performClick()
                    widgetState.checked = original.isChecked
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                CupertinoCheckBox(
                    checked = widgetState.checked,
                    onCheckedChange = {
                        original.performClick()
                        widgetState.checked = original.isChecked
                    },
                    enabled = widgetState.enabled
                )
                if (widgetState.text.isNotEmpty()) {
                    CupertinoText(
                        text = widgetState.text,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }

    private fun replaceSmoothCheckBox(parent: ViewGroup, original: SmoothCheckBox) {
        val state = CupertinoWidgetState().apply {
            checked = original.isChecked
            enabled = original.isEnabled
        }
        replace(parent, original, state) { widgetState, modifier ->
            CupertinoCheckBox(
                checked = widgetState.checked,
                onCheckedChange = {
                    original.performClick()
                    widgetState.checked = original.isChecked
                },
                modifier = modifier,
                enabled = widgetState.enabled
            )
        }
    }

    private fun replaceRadioButton(parent: ViewGroup, original: RadioButton) {
        if (original.text.isNullOrBlank()) return
        val state = CupertinoWidgetState().apply {
            captureText(original)
            checked = original.isChecked
        }
        replace(parent, original, state) { widgetState, modifier ->
            val colors = if (widgetState.checked) {
                CupertinoButtonDefaults.filledButtonColors()
            } else {
                CupertinoButtonDefaults.grayButtonColors()
            }
            CupertinoButton(
                onClick = {
                    original.performClick()
                    syncRadioGroupState(original)
                },
                modifier = modifier,
                enabled = widgetState.enabled,
                size = CupertinoButtonSize.Small,
                colors = colors
            ) {
                CupertinoText(
                    text = widgetState.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    private fun spinnerItems(original: MaterialSpinner): List<String> {
        val adapter = original.adapter
        if (adapter != null) {
            // MaterialSpinnerAdapter 的 count 比完整选项少一，用于在下拉列表中
            // 排除当前选中项；get(index) 仍按原始下标取值。
            val count = (adapter.count + 1).coerceAtLeast(0)
            return (0 until count).map { index ->
                spinnerItemText(adapter.get(index))
            }
        }
        val items = original.getItems<Any?>()
        return items?.map { spinnerItemText(it) }.orEmpty()
    }

    private fun spinnerItemText(item: Any?): String {
        val text = item?.toString().orEmpty()
        if (!text.contains('<') || !text.contains('>')) return text
        @Suppress("DEPRECATION")
        return Html.fromHtml(text).toString()
    }

    private fun selectSpinnerIndex(original: MaterialSpinner, index: Int) {
        val adapter = original.adapter ?: return
        val selectedIndex = original.selectedIndex
        if (index == selectedIndex) return
        // 原生下拉列表不包含当前选中项，将完整列表下标换算成下拉位置，
        // 复用 MaterialSpinner 自身的点击处理以保留监听和末尾项选择。
        val position = if (index > selectedIndex) index - 1 else index
        if (position < 0 || position >= adapter.count) return
        if (!original.listView.performItemClick(null, position, position.toLong())) {
            // adapter.count 比完整选项少一，因此完整列表最后一项下标等于 count。
            if (index in 0..adapter.count) {
                original.selectedIndex = index
            }
        }
    }

    private fun replaceSpinner(parent: ViewGroup, original: MaterialSpinner) {
        val state = CupertinoWidgetState().apply {
            text = original.text?.toString().orEmpty()
            enabled = original.isEnabled
            items = spinnerItems(original)
        }
        replace(parent, original, state) { widgetState, modifier ->
            CupertinoSpinnerContent(original, widgetState, modifier)
        }
    }

    private fun syncRadioGroupState(original: RadioButton) {
        val group = original.parent as? RadioGroup ?: return
        for (index in 0 until group.childCount) {
            val radioButton = group.getChildAt(index) as? RadioButton ?: continue
            val state = radioButton.getTag(R.id.cupertino_widget_state)
                    as? CupertinoWidgetState ?: continue
            state.checked = radioButton.isChecked
        }
    }

    private fun replaceSeekBar(parent: ViewGroup, original: XSeekBar) {
        val min = original.min
        val max = original.max.coerceAtLeast(min + 1)
        val state = CupertinoWidgetState().apply {
            value = original.selectedNumber.toFloat().coerceIn(min.toFloat(), max.toFloat())
            enabled = original.isEnabled
        }
        replace(parent, original, state) { widgetState, modifier ->
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CupertinoSlider(
                    value = widgetState.value,
                    onValueChange = { value ->
                        val number = value.roundToInt()
                        widgetState.value = value
                        // setDefaultValue() 内部会通知原有监听器。
                        original.setDefaultValue(number)
                    },
                    modifier = Modifier.weight(1f),
                    enabled = widgetState.enabled,
                    valueRange = min.toFloat()..max.toFloat()
                )
                CupertinoText(
                    text = widgetState.value.roundToInt().toString(),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .width(42.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }

    private fun replaceRangeSlider(parent: ViewGroup, original: XRangeSlider) {
        val min = original.min
        val max = original.max.coerceAtLeast(min + 1)
        val state = CupertinoWidgetState().apply {
            value = original.selectedMin.toFloat().coerceIn(min.toFloat(), max.toFloat())
            secondaryValue = original.selectedMax.toFloat().coerceIn(min.toFloat(), max.toFloat())
            enabled = original.isEnabled
        }
        replace(parent, original, state) { widgetState, modifier ->
            Column(modifier = modifier) {
                CupertinoRangeSlider(
                    value = widgetState.value..widgetState.secondaryValue,
                    onValueChange = { range ->
                        val newMin = range.start.roundToInt()
                        val newMax = range.endInclusive.roundToInt()
                        val oldMin = widgetState.value.roundToInt()
                        val oldMax = widgetState.secondaryValue.roundToInt()
                        widgetState.value = range.start
                        widgetState.secondaryValue = range.endInclusive
                        if (newMin != oldMin) {
                            invokeRangeSliderValue(original, true, newMin)
                        }
                        if (newMax != oldMax) {
                            invokeRangeSliderValue(original, false, newMax)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = widgetState.enabled,
                    valueRange = min.toFloat()..max.toFloat()
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    CupertinoText(
                        text = widgetState.value.roundToInt().toString(),
                        style = CupertinoTheme.typography.footnote
                    )
                    Box(modifier = Modifier.weight(1f))
                    CupertinoText(
                        text = widgetState.secondaryValue.roundToInt().toString(),
                        style = CupertinoTheme.typography.footnote,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }

    @Composable
    private fun CupertinoLabel(
        original: TextView,
        state: CupertinoWidgetState,
        modifier: Modifier,
    ) {
        val density = LocalDensity.current
        val fontSize = with(density) { state.textSizePx.toSp() }
        val fontWeight = if (state.bold) FontWeight.Bold else null
        val fontStyle = if (state.italic) FontStyle.Italic else null
        val absoluteGravity = Gravity.getAbsoluteGravity(
            state.gravity,
            original.layoutDirection
        )
        val textAlign = when (absoluteGravity and Gravity.HORIZONTAL_GRAVITY_MASK) {
            Gravity.CENTER_HORIZONTAL -> TextAlign.Center
            Gravity.RIGHT -> TextAlign.Right
            else -> TextAlign.Left
        }
        val overflow = if (state.ellipsized) TextOverflow.Ellipsis else TextOverflow.Clip
        var labelModifier = modifier
        if (state.clickable) {
            labelModifier = labelModifier.clickable(enabled = state.enabled) {
                original.performClick()
            }
        }
        CupertinoText(
            text = state.text,
            modifier = labelModifier,
            color = androidx.compose.ui.graphics.Color(state.textColor),
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            textAlign = textAlign,
            overflow = overflow,
            maxLines = state.maxLines.coerceAtLeast(1)
        )
    }

    @Composable
    private fun CupertinoButtonContent(
        original: TextView,
        state: CupertinoWidgetState,
        modifier: Modifier,
    ) {
        val colors = when (original.id) {
            R.id.btn_save -> CupertinoButtonDefaults.filledButtonColors()
            R.id.btn_test -> CupertinoButtonDefaults.tintedButtonColors()
            else -> CupertinoButtonDefaults.grayButtonColors()
        }
        val density = LocalDensity.current
        val fontSize = if (state.textSizePx > 0f) {
            with(density) { state.textSizePx.toSp() }
        } else {
            TextUnit.Unspecified
        }
        CupertinoButton(
            onClick = { original.performClick() },
            modifier = modifier,
            enabled = state.enabled,
            size = CupertinoButtonSize.Small,
            colors = colors
        ) {
            CupertinoText(
                text = state.text,
                fontSize = fontSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    @Composable
    private fun CupertinoTextFieldContent(
        original: EditText,
        state: CupertinoWidgetState,
        modifier: Modifier,
    ) {
        val inputType = state.inputType
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS
        val keyboardType = when (inputClass) {
            InputType.TYPE_CLASS_NUMBER -> when {
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD -> KeyboardType.NumberPassword
                flags and InputType.TYPE_NUMBER_FLAG_DECIMAL != 0 -> KeyboardType.Decimal
                else -> KeyboardType.Number
            }

            InputType.TYPE_CLASS_PHONE -> KeyboardType.Phone
            InputType.TYPE_CLASS_TEXT -> when (variation) {
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS -> KeyboardType.Email
                InputType.TYPE_TEXT_VARIATION_URI -> KeyboardType.Uri
                InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD -> KeyboardType.Password

                else -> KeyboardType.Text
            }

            else -> KeyboardType.Text
        }
        val hadFocus = remember { mutableStateOf(false) }
        val focusModifier = Modifier
            .focusRequester(state.focusRequester)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    if (!hadFocus.value) {
                        hadFocus.value = true
                        notifyFocusChange(original, true)
                    }
                } else if (hadFocus.value) {
                    hadFocus.value = false
                    notifyFocusChange(original, false)
                }
            }
        Column(modifier = modifier) {
            val text = state.text
            val selection = TextRange(
                state.selectionStart.coerceIn(0, text.length),
                state.selectionEnd.coerceIn(0, text.length)
            )
            CupertinoTextField(
                value = TextFieldValue(
                    text = text,
                    selection = selection,
                    composition = state.composition
                ),
                onValueChange = { value ->
                    val acceptedText = if (original.text?.toString() != value.text) {
                        // 原 EditText 可能配置了输入过滤器或格式化监听，以实际接受
                        // 后的文本为准，避免 Compose 显示被过滤掉的字符。
                        original.setText(value.text)
                        original.text?.toString().orEmpty()
                    } else {
                        value.text
                    }
                    val maxLength = original.text?.length ?: 0
                    val start = value.selection.start.coerceIn(0, maxLength)
                    val end = value.selection.end.coerceIn(0, maxLength)
                    state.text = acceptedText
                    state.selectionStart = start
                    state.selectionEnd = end
                    state.composition = if (acceptedText == value.text) {
                        value.composition
                    } else {
                        null
                    }
                    if (original.selectionStart != start || original.selectionEnd != end) {
                        original.setSelection(start, end)
                    }
                },
                modifier = if (state.fillWidth) {
                    focusModifier.fillMaxWidth()
                } else {
                    focusModifier
                },
                enabled = state.enabled,
                readOnly = !state.enabled || state.inputType == InputType.TYPE_NULL,
                placeholder = state.hint?.takeIf { it.isNotEmpty() }?.let {
                    { CupertinoText(it) }
                },
                trailingIcon = {
                    CupertinoTextFieldAction(original, state, hadFocus.value)
                },
                visualTransformation = if (state.password && !state.passwordVisible) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = if (state.singleLine) ImeAction.Done else ImeAction.Default
                ),
                singleLine = state.singleLine,
                maxLines = if (state.singleLine) 1 else state.maxLines.coerceAtLeast(1)
            )
            val errorText = state.error
            if (!errorText.isNullOrEmpty()) {
                CupertinoText(
                    text = errorText,
                    modifier = Modifier.padding(top = 2.dp),
                    color = androidx.compose.ui.graphics.Color(errorColor),
                    style = CupertinoTheme.typography.footnote
                )
            }
        }
    }

    @Composable
    private fun CupertinoTextFieldAction(
        original: EditText,
        state: CupertinoWidgetState,
        hasFocus: Boolean,
    ) {
        // 与 MaterialEditText 一致：操作按钮仅在有焦点、已启用且文本非空时显示；
        // 同时配置清除和密码按钮时，原控件优先执行清除。
        if (!hasFocus || !state.enabled || state.text.isEmpty()) return
        when {
            state.showClearButton -> CupertinoIcon(
                imageVector = CupertinoIcons.Outlined.XmarkCircle,
                contentDescription = original.context.getString(R.string.clear),
                modifier = Modifier
                    .size(18.dp)
                    .clickable { clearEditText(original, state) }
            )

            state.showPasswordButton -> CupertinoText(
                text = original.context.getString(
                    if (state.passwordVisible) R.string.hide_password
                    else R.string.show_password
                ),
                modifier = Modifier.clickable {
                    togglePasswordVisibility(original, state)
                },
                style = CupertinoTheme.typography.footnote
            )
        }
    }

    private fun clearEditText(original: EditText, state: CupertinoWidgetState) {
        if (original is MaterialEditText) {
            original.clear()
        } else {
            original.text?.clear()
        }
        state.text = original.text?.toString().orEmpty()
        state.composition = null
        state.captureSelection(original)
        state.error = original.error?.toString()
    }

    private fun togglePasswordVisibility(
        original: EditText,
        state: CupertinoWidgetState,
    ) {
        val showPassword = !state.passwordVisible
        val selectionStart = original.selectionStart
        val selectionEnd = original.selectionEnd
        original.transformationMethod = if (showPassword) {
            null
        } else {
            state.passwordTransformation ?: PasswordTransformationMethod.getInstance()
        }
        if (selectionStart >= 0 && selectionEnd >= 0) {
            original.setSelection(selectionStart, selectionEnd)
        }
        state.passwordVisible = showPassword
        state.captureSelection(original)
    }

    private fun notifyFocusChange(original: EditText, hasFocus: Boolean) {
        val state = original.getTag(R.id.cupertino_widget_state) as? CupertinoWidgetState
        if (!hasFocus && original is MaterialEditText && original.isValidateOnFocusLost) {
            // MaterialEditText 的内部焦点监听负责失焦校验；原控件不再获得焦点，
            // 因此在这里补齐与内部监听相同的校验顺序。
            original.validate()
            state?.error = original.error?.toString()
        }
        val listener = original.getTag(R.id.cupertino_focus_listener)
                as? View.OnFocusChangeListener ?: return
        listener.onFocusChange(original, hasFocus)
        state?.error = original.error?.toString()
    }

    @Composable
    private fun CupertinoSpinnerContent(
        original: MaterialSpinner,
        state: CupertinoWidgetState,
        modifier: Modifier,
    ) {
        Box(modifier = modifier) {
            CupertinoButton(
                onClick = { state.expanded = true },
                enabled = state.enabled && state.items.isNotEmpty(),
                size = CupertinoButtonSize.Small,
                colors = CupertinoButtonDefaults.grayButtonColors()
            ) {
                CupertinoText(
                    text = state.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CupertinoDropdownMenu(
                expanded = state.expanded,
                onDismissRequest = { state.expanded = false }
            ) {
                SpinnerMenuItems(original, state)
            }
        }
    }

    @Composable
    private fun CupertinoMenuScope.SpinnerMenuItems(
        original: MaterialSpinner,
        state: CupertinoWidgetState,
    ) {
        val selectedIndex = original.selectedIndex
        state.items.forEachIndexed { index, item ->
            MenuPickerAction(
                isSelected = index == selectedIndex,
                onClick = {
                    state.expanded = false
                    selectSpinnerIndex(original, index)
                    state.text = original.text?.toString().orEmpty()
                },
                title = { CupertinoText(item) }
            )
        }
    }

    private fun replace(
        parent: ViewGroup,
        original: View,
        state: CupertinoWidgetState,
        content: @Composable (CupertinoWidgetState, Modifier) -> Unit,
    ) {
        if (parent.indexOfChild(original) < 0) return
        if (parent is GridLayout) {
            replaceGridChild(parent, original, state, content)
            return
        }
        val sourceLayoutParams = original.layoutParams
        state.fillWidth = isFillWidth(sourceLayoutParams)
        val displayLayoutParams = copyLayoutParams(sourceLayoutParams)
        val composeView = createComposeView(
            original,
            state,
            displayLayoutParams,
            displayLayoutParams,
            content
        )

        // 保留原 View 的 ID、父子关系和业务监听，仅将布局尺寸置零。
        // ComposeView 作为相邻的显示层，避免 RadioGroup 和 findViewById 失效。
        val index = parent.indexOfChild(original)
        original.setTag(R.id.cupertino_replaced, true)
        original.layoutParams = hiddenLayoutParams(sourceLayoutParams)
        disableOriginalFocus(original)
        parent.addView(composeView, index + 1)
        registerReplacement(composeView, original, state)
    }

    /**
     * GridLayout 的单元格位置由 LayoutParams 中的行列规格决定，隐藏原控件
     * 仍会占用一个自动分配的单元格。将原控件和显示层一起放入容器，既保留
     * 原有行列与权重，又避免隐藏控件参与 GridLayout 排版。
     */
    private fun replaceGridChild(
        gridLayout: GridLayout,
        original: View,
        state: CupertinoWidgetState,
        content: @Composable (CupertinoWidgetState, Modifier) -> Unit,
    ) {
        val sourceLayoutParams = original.layoutParams
        val index = gridLayout.indexOfChild(original)
        state.fillWidth = isFillWidth(sourceLayoutParams)
        val wrapper = FrameLayout(original.context)
        wrapper.layoutParams = copyLayoutParams(sourceLayoutParams)
        wrapper.visibility = original.visibility

        val composeView = createComposeView(
            original,
            state,
            gridChildLayoutParams(sourceLayoutParams),
            sourceLayoutParams,
            content
        )

        gridLayout.removeViewAt(index)
        original.setTag(R.id.cupertino_replaced, true)
        original.layoutParams = FrameLayout.LayoutParams(0, 0)
        disableOriginalFocus(original)
        gridLayout.addView(wrapper, index)
        wrapper.addView(original)
        wrapper.addView(composeView)
        composeView.setTag(R.id.cupertino_container, wrapper)
        registerReplacement(composeView, original, state)
    }

    private fun createComposeView(
        original: View,
        state: CupertinoWidgetState,
        layoutParams: ViewGroup.LayoutParams?,
        modifierLayoutParams: ViewGroup.LayoutParams?,
        content: @Composable (CupertinoWidgetState, Modifier) -> Unit,
    ): ComposeView {
        val composeView = ComposeView(original.context)
        composeView.layoutParams = layoutParams
        composeView.visibility = original.visibility
        composeView.alpha = original.alpha
        composeView.setTag(R.id.cupertino_original_view, original)
        composeView.setTag(R.id.cupertino_replaced, true)
        original.setTag(R.id.cupertino_widget_state, state)
        original.setTag(R.id.cupertino_replacement_view, composeView)
        composeView.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnDetachedFromWindow
        )
        composeView.setContent {
            CupertinoTheme {
                content(state, modifierFor(original, modifierLayoutParams))
            }
        }
        return composeView
    }

    private fun registerReplacement(
        composeView: ComposeView,
        original: View,
        state: CupertinoWidgetState,
    ) {
        val update = {
            syncOriginalState(original, state, composeView)
        }
        if (composeView.isAttachedToWindow) {
            update()
            CupertinoViewSync.register(composeView, update)
        }
        composeView.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                update()
                CupertinoViewSync.register(composeView, update)
            }

            override fun onViewDetachedFromWindow(v: View) {
                CupertinoViewSync.unregister(composeView)
            }
        })
    }

    private fun gridChildLayoutParams(source: ViewGroup.LayoutParams?): FrameLayout.LayoutParams {
        fun dimension(size: Int?): Int {
            return when (size) {
                ViewGroup.LayoutParams.WRAP_CONTENT -> ViewGroup.LayoutParams.WRAP_CONTENT
                else -> ViewGroup.LayoutParams.MATCH_PARENT
            }
        }
        return FrameLayout.LayoutParams(
            dimension(source?.width),
            dimension(source?.height)
        )
    }

    private fun isFillWidth(source: ViewGroup.LayoutParams?): Boolean {
        val linearWeight = (source as? LinearLayout.LayoutParams)
            ?.weight?.let { it > 0f } == true
        val gridWeighted = source is GridLayout.LayoutParams && source.width == 0
        return source?.width == ViewGroup.LayoutParams.MATCH_PARENT ||
                linearWeight || gridWeighted
    }

    private fun disableOriginalFocus(original: View) {
        // 原控件仅保留业务状态和事件，不再参与焦点遍历，避免出现不可见的
        // 焦点落点；Compose 显示层负责实际焦点和键盘交互。
        original.isFocusable = false
        original.isFocusableInTouchMode = false
        if (original.isFocused) original.clearFocus()
    }

    private fun copyLayoutParams(source: ViewGroup.LayoutParams?): ViewGroup.LayoutParams? {
        if (source == null) return null
        val reflectedCopy = try {
            val constructor = source.javaClass.getDeclaredConstructor(source.javaClass)
            constructor.isAccessible = true
            constructor.newInstance(source) as? ViewGroup.LayoutParams
        } catch (_: Exception) {
            null
        }
        if (reflectedCopy != null) return reflectedCopy

        val copy = when (source) {
            is GridLayout.LayoutParams -> GridLayout.LayoutParams(source)
            is TableLayout.LayoutParams -> TableLayout.LayoutParams(
                source.width,
                source.height,
                source.weight
            )

            is RelativeLayout.LayoutParams -> RelativeLayout.LayoutParams(source)
            is LinearLayout.LayoutParams -> LinearLayout.LayoutParams(source)
            is FrameLayout.LayoutParams -> FrameLayout.LayoutParams(source)
            is ViewGroup.MarginLayoutParams -> ViewGroup.MarginLayoutParams(
                source.width,
                source.height
            )

            else -> ViewGroup.LayoutParams(source.width, source.height)
        }
        if (source is ViewGroup.MarginLayoutParams && copy is ViewGroup.MarginLayoutParams) {
            copy.leftMargin = source.leftMargin
            copy.topMargin = source.topMargin
            copy.rightMargin = source.rightMargin
            copy.bottomMargin = source.bottomMargin
        }
        return copy
    }

    private fun hiddenLayoutParams(source: ViewGroup.LayoutParams?): ViewGroup.LayoutParams {
        val hidden = copyLayoutParams(source) ?: ViewGroup.LayoutParams(0, 0)
        hidden.width = 0
        hidden.height = 0
        if (hidden is ViewGroup.MarginLayoutParams) {
            hidden.leftMargin = 0
            hidden.topMargin = 0
            hidden.rightMargin = 0
            hidden.bottomMargin = 0
        }
        if (hidden is LinearLayout.LayoutParams) {
            hidden.weight = 0f
        }
        return hidden
    }

    private fun syncReplacement(original: View) {
        val replacement = original.getTag(R.id.cupertino_replacement_view) as? ComposeView
            ?: return
        val state = original.getTag(R.id.cupertino_widget_state) as? CupertinoWidgetState
            ?: return
        syncOriginalState(original, state, replacement)
    }

    private fun syncOriginalState(
        original: View,
        state: CupertinoWidgetState,
        replacement: ComposeView,
    ) {
        val container = replacement.getTag(R.id.cupertino_container) as? View
        if (container != null) {
            container.visibility = original.visibility
        }
        replacement.visibility = original.visibility
        replacement.alpha = original.alpha
        state.enabled = original.isEnabled
        when (original) {
            is MaterialSpinner -> {
                state.text = original.text?.toString().orEmpty()
                state.items = spinnerItems(original)
            }

            is EditText -> {
                val oldText = state.text
                state.captureText(original)
                if (oldText != state.text) {
                    state.composition = null
                }
                state.captureSelection(original)
                state.inputType = original.inputType
                state.singleLine = original.maxLines == 1
                state.hint = editTextHint(original)
                state.password = editTextPassword(original)
                state.passwordVisible = original.transformationMethod == null
                if (original.transformationMethod != null) {
                    state.passwordTransformation = original.transformationMethod
                }
                state.showClearButton = editTextShowClearButton(original)
                state.showPasswordButton = editTextShowPasswordButton(original)
                state.error = original.error?.toString()
            }

            is TextView -> state.captureText(original)
        }
        when (original) {
            is SmoothCheckBox -> state.checked = original.isChecked
            is CheckBox -> state.checked = original.isChecked
            is RadioButton -> state.checked = original.isChecked
            is CompoundButton -> state.checked = original.isChecked
        }
        when (original) {
            is XSeekBar -> state.value = original.selectedNumber.toFloat()
            is XRangeSlider -> {
                state.value = original.selectedMin.toFloat()
                state.secondaryValue = original.selectedMax.toFloat()
            }
        }
    }

    @Composable
    private fun modifierFor(
        original: View,
        layoutParams: ViewGroup.LayoutParams?,
    ): Modifier {
        val density = LocalDensity.current
        var modifier: Modifier = Modifier
        val linearWeight = (layoutParams as? LinearLayout.LayoutParams)
            ?.weight?.let { it > 0f } == true
        val gridWeighted = layoutParams is GridLayout.LayoutParams &&
                layoutParams.width == 0
        val fillWidth = layoutParams?.width == ViewGroup.LayoutParams.MATCH_PARENT ||
                linearWeight || gridWeighted
        if (fillWidth) modifier = modifier.fillMaxWidth()
        if (layoutParams?.height == ViewGroup.LayoutParams.MATCH_PARENT ||
            linearWeight && layoutParams?.height == 0
        ) {
            modifier = modifier.fillMaxHeight()
        }
        if (original.minimumHeight > 0) {
            modifier = modifier.defaultMinSize(
                minHeight = with(density) { original.minimumHeight.toDp() }
            )
        }
        val left = with(density) { original.paddingLeft.toDp() }
        val top = with(density) { original.paddingTop.toDp() }
        val right = with(density) { original.paddingRight.toDp() }
        val bottom = with(density) { original.paddingBottom.toDp() }
        if (left.value > 0f || top.value > 0f || right.value > 0f || bottom.value > 0f) {
            // 原 View 的 left/right 是绝对方向，避免 RTL 下被 start/end 互换。
            modifier = modifier.absolutePadding(
                left = left,
                top = top,
                right = right,
                bottom = bottom
            )
        }
        return modifier
    }

    private fun styleTitleBar(titleBar: TitleBar) {
        titleBar.setBackgroundColor(systemBackground)
        titleBar.setTitleColor(labelColor)
        titleBar.setSubTitleColor(secondaryLabelColor)
        titleBar.setLeftTextColor(labelColor)
        titleBar.setDividerColor(Color.TRANSPARENT)
        tintTitleBarIcons(titleBar)
    }

    private fun tintTitleBarIcons(view: View) {
        if (view is ImageView) {
            view.setColorFilter(labelColor)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                tintTitleBarIcons(view.getChildAt(index))
            }
        }
    }

    @SuppressLint("DiscouragedPrivateApi", "PrivateApi")
    private fun invokeRangeSliderValue(original: XRangeSlider, min: Boolean, value: Int) {
        try {
            val methodName = if (min) "setSelectedMin" else "setSelectedMax"
            val method = XRangeSlider::class.java.getDeclaredMethod(methodName, Int::class.java)
            method.isAccessible = true
            method.invoke(original, value)
        } catch (_: Exception) {
            // 兼容 release 混淆后私有方法名变化的情况
            if (min) {
                original.setStartingMinMax(value, original.selectedMax)
            } else {
                original.setStartingMinMax(original.selectedMin, value)
            }
        }
    }

    private class CupertinoWidgetState {
        val focusRequester = FocusRequester()
        var text by mutableStateOf("")
        var checked by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        var value by mutableStateOf(0f)
        var secondaryValue by mutableStateOf(0f)
        var items by mutableStateOf<List<String>>(emptyList())
        var expanded by mutableStateOf(false)
        var inputType by mutableStateOf(0)
        var singleLine by mutableStateOf(false)
        var maxLines by mutableStateOf(Int.MAX_VALUE)
        var hint by mutableStateOf<String?>(null)
        var password by mutableStateOf(false)
        var passwordVisible by mutableStateOf(false)
        var passwordTransformation: TransformationMethod? = null
        var showClearButton by mutableStateOf(false)
        var showPasswordButton by mutableStateOf(false)
        var error by mutableStateOf<String?>(null)
        var fillWidth by mutableStateOf(false)
        var textColor by mutableStateOf(Color.BLACK)
        var textSizePx by mutableStateOf(0f)
        var bold by mutableStateOf(false)
        var italic by mutableStateOf(false)
        var gravity by mutableStateOf(Gravity.START)
        var ellipsized by mutableStateOf(false)
        var clickable by mutableStateOf(false)
        var selectionStart by mutableStateOf(0)
        var selectionEnd by mutableStateOf(0)
        var composition by mutableStateOf<TextRange?>(null)

        fun captureSelection(original: EditText) {
            selectionStart = original.selectionStart
            selectionEnd = original.selectionEnd
        }

        fun captureText(original: TextView) {
            text = original.text?.toString().orEmpty()
            enabled = original.isEnabled
            clickable = original.isClickable
            maxLines = original.maxLines
            textColor = original.currentTextColor
            textSizePx = original.textSize
            bold = original.typeface?.isBold == true
            italic = original.typeface?.isItalic == true
            gravity = original.gravity
            ellipsized = original.ellipsize != null
        }
    }
}

fun EditText.setOnCupertinoFocusChangeListener(listener: View.OnFocusChangeListener) {
    CupertinoUi.setOnFocusChangeListener(this, listener)
}

private object CupertinoViewSync {
    private val handler = Handler(Looper.getMainLooper())
    private val entries = LinkedHashMap<ComposeView, () -> Unit>()
    private var running = false

    private val ticker = object : Runnable {
        override fun run() {
            val snapshot = synchronized(this@CupertinoViewSync) { entries.toMap() }
            snapshot.forEach { (_, update) -> update() }
            if (snapshot.isNotEmpty()) {
                handler.postDelayed(this, 200)
            } else {
                running = false
            }
        }
    }

    fun register(view: ComposeView, update: () -> Unit) {
        synchronized(this) {
            entries[view] = update
            if (!running) {
                running = true
                handler.postDelayed(ticker, 200)
            }
        }
    }

    fun unregister(view: ComposeView) {
        synchronized(this) {
            entries.remove(view)
        }
    }
}