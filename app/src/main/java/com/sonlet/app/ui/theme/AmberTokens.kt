package com.sonlet.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Amber Roundel 设计令牌(唯一事实来源,对应根目录 DESIGN.md)。
 *
 * 本地实现的取舍:
 * - 样式原生是 iOS,Avenir Next 在 Android 上不存在,统一用系统无衬线 + Black 字重近似;
 *   中文由系统字体承担,PingFang 的 Semibold/Bold 映射到 [FontWeight.Bold]/[Black]。
 * - 只实现深色外观:样式本身没有浅色版本,派生的浅色只是备选,做了就会分叉两套视觉。
 * - 圆角只保留 2dp / 4dp / 胶囊 三档,不引入 8/12/16dp。
 */
object AmberColors {
    /** 画布:整块 #0D0D0D 铺满,页头与底栏同色,不是纯黑 */
    val Stage = Color(0xFF0D0D0D)
    /** 按下态行背景,只在一瞬间出现,从不作为静态表面 */
    val Pressed = Color(0xFF1A1A1A)
    /** 1dp 分隔线 */
    val Hairline = Color(0xFF232323)
    /** 未选中胶囊描边、空进度条、空心圆环 */
    val Keyline = Color(0xFF3A3A3A)
    /** 「一组东西」叠在图上方那两块薄板 */
    val SlabBack = Color(0xFF2A2A2A)
    val SlabFront = Color(0xFF444444)

    val Text = Color(0xFFFFFFFF)
    val Grey = Color(0xFFB4B4B4)
    val Meta = Color(0xFF6F6F6F)

    /** 唯一强调色;上面只放白 */
    val Amber = Color(0xFFFFA200)
    val AmberPressed = Color(0xFFE08E00)
    val OnAmber = Color(0xFFFFFFFF)

    /** 图片配色:界面本身不用,只在方块海报里出现 */
    val PictureFields = listOf(
        Color(0xFFFF5C8A), Color(0xFF1B1F4B), Color(0xFFC8102E), Color(0xFF2643E9),
        Color(0xFF0E5E6F), Color(0xFF0B8F5A), Color(0xFF5B2A86), Color(0xFFF6C02C),
        Color(0xFFFF4D2E), Color(0xFF18A7C9),
    )
    val PicturePaper = Color(0xFFF7F2E8)
    val PictureInk = Color(0xFF15090B)
    val PictureCoral = Color(0xFFFF6B4A)
    val PictureLime = Color(0xFFC6F432)
    val PictureSun = Color(0xFFFFD23F)

    /** 校验/测试里需要固定名字的语义别名 */
    val Transparent = Color.Transparent
}

/** 间距:基准 2dp;屏边距 20dp;内容自顶部 62dp 起 */
object AmberSpace {
    val hair = 2.dp
    val xs = 4.dp
    val s = 6.dp
    val m = 8.dp
    val l = 10.dp
    val xl = 12.dp
    val xxl = 14.dp
    val gap = 16.dp
    val big = 18.dp
    val margin = 20.dp
    val section = 24.dp
    val control = 42.dp
    val contentTop = 62.dp
    val rowHeight = 72.dp
    val headerHeight = 40.dp
}

/** 尺寸:圆盘、胶囊、图片方块 */
object AmberSizes {
    val roundel = 24.dp
    val roundelGlyph = 11.sp
    val disc = 70.dp
    val discFloating = 56.dp
    val discGlyph = 28.dp
    val capsuleHeight = 32.dp
    val capsulePadding = 15.dp
    val pictureSmall = 40.dp
    val pictureRow = 52.dp
    val pictureTile = 124.dp
    val hairline = 1.dp
    val touchTarget = 44.dp
    val barWidth = 3.2.dp
    val barGap = 2.3.dp
    val barMax = 54.dp
}

object AmberType {
    private val sans = FontFamily.SansSerif

    /** 页面标题:Heavy 21 CAPS,负字距 */
    val pageTitle = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Black, fontSize = 21.sp,
        letterSpacing = (-0.3).sp, lineHeight = 23.sp,
    )
    /** 区块标题:Heavy 14 CAPS */
    val sectionHead = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Black, fontSize = 14.sp,
        letterSpacing = (-0.1).sp, lineHeight = 17.sp,
    )
    /** 行标题:白色 Bold 15 */
    val rowTitle = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 15.sp,
        letterSpacing = 0.sp, lineHeight = 19.sp,
    )
    /** 行上方的说明行:灰色 Regular 14,永远在标题之上 */
    val rowOverline = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 14.sp,
        letterSpacing = 0.sp, lineHeight = 18.sp,
    )
    /** 大数字:Heavy 58,负字距 */
    val heroFigure = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Black, fontSize = 58.sp,
        letterSpacing = (-2).sp, lineHeight = 56.sp,
    )
    /** 数字后的分母/单位:Heavy 20 灰色 */
    val heroDenominator = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Black, fontSize = 20.sp,
        letterSpacing = (-0.4).sp, lineHeight = 22.sp,
    )
    /** 小号全大写标签:Bold 10,正字距 */
    val capsCaption = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 10.sp,
        letterSpacing = 0.5.sp, lineHeight = 13.sp,
    )
    /** 琥珀色文字链接:Bold 11 CAPS */
    val capsLink = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 11.sp,
        letterSpacing = 0.2.sp, lineHeight = 14.sp,
    )
    /** 胶囊标签:Bold 13 */
    val capsuleLabel = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 13.sp,
        letterSpacing = 0.sp, lineHeight = 16.sp,
    )
    /** 正文:编辑器里的书写体 */
    val body = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 16.sp,
        letterSpacing = 0.sp, lineHeight = 26.sp,
    )
    /** 图表上的数值:Heavy 15 */
    val chartValue = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.Black, fontSize = 15.sp,
        letterSpacing = 0.sp, lineHeight = 18.sp, textAlign = TextAlign.Center,
    )
}
