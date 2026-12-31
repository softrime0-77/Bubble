package com.bubble.game.ui

import androidx.compose.ui.platform.testTag
import com.bubble.game.analytics.Track
import com.bubble.game.i18n.tr
import com.bubble.game.data.WeeklyRanking
import com.bubble.game.data.Invite
import com.bubble.game.data.Country
import com.bubble.game.billing.BillingManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import com.bubble.game.i18n.Lang

import android.app.Activity
import com.bubble.game.ads.AdManager
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.graphicsLayer
import com.bubble.game.game.Shop
import com.bubble.game.game.Rank
import com.bubble.game.game.Tier
import com.bubble.game.game.Animal
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bubble.game.data.OnlineRepository
import com.bubble.game.game.AiLevel
import com.bubble.game.game.GameLogic
import com.bubble.game.game.Move
import com.bubble.game.game.Side
import androidx.compose.foundation.border
import com.bubble.game.game.shownSkin
import kotlinx.coroutines.delay

/** 이 캐릭터의 음악을 쓸 수 있는지: 산 스킨 · 무료 햄스터 · 계급 유니콘 */
internal fun ownsMusic(p: com.bubble.game.data.Profile?, a: Animal?): Boolean = when {
    a == null || a == Animal.HAMSTER -> true
    p == null -> false
    a.rankOnly -> p.score >= a.rankMin
    a.cosmetic -> a in p.skins
    else -> false
}

/** 🎵 로비 음악 고르기: 산 캐릭터의 음악으로 바꿀 수 있어요 (곡을 누르면 바로 들려요) */
@Composable
private fun MusicPicker(p: com.bubble.game.data.Profile?, onClose: () -> Unit) {
    val choice = com.bubble.game.audio.Music.lobbyChoice
    val options: List<Pair<String?, String>> = listOf(
        null to tr("🏠 기본 로비 곡", "🏠 Default lobby song", ja = "🏠 いつものロビー曲", zh = "🏠 默认大厅音乐", th = "🏠 เพลงล็อบบี้พื้นฐาน", vi = "🏠 Nhạc sảnh mặc định", id = "🏠 Lagu lobi bawaan", hi = "🏠 लॉबी का डिफ़ॉल्ट गाना", ar = "🏠 أغنية الردهة الافتراضية", es = "🏠 Canción del vestíbulo por defecto", fr = "🏠 Musique du lobby par défaut", de = "🏠 Standard-Lobbysong", pt = "🏠 Música padrão do lobby", ru = "🏠 Стандартная музыка лобби", tw = "🏠 預設大廳音樂"),
        "CAT" to tr("🐱 기본 고양이", "🐱 Basic cat", ja = "🐱 ふつうのネコ", zh = "🐱 基础猫咪", th = "🐱 แมวพื้นฐาน", vi = "🐱 Mèo cơ bản", id = "🐱 Kucing dasar", hi = "🐱 साधारण बिल्ली", ar = "🐱 قط عادي", es = "🐱 Gato básico", fr = "🐱 Chat de base", de = "🐱 Standardkatze", pt = "🐱 Gato básico", ru = "🐱 Обычный кот", tw = "🐱 基礎貓咪"),
        Animal.HAMSTER.name to "🐹 ${Animal.HAMSTER.label}",
    ) + (Animal.entries.filter { it.cosmetic && !it.retired && it != Animal.TRAITOR_CAT && (it.onSale(System.currentTimeMillis()) || ownsMusic(p, it)) } + Animal.entries.filter { it.rankOnly }).map { it.name to it.label } // 배신냥은 기본 고양이 곡과 같아서 뺌
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(tr("닫기", "Close", ja = "閉じる", zh = "关闭", th = "ปิด", vi = "Đóng", id = "Tutup", hi = "बंद करें", ar = "إغلاق", es = "Cerrar", fr = "Fermer", de = "Schließen", pt = "Fechar", ru = "Закрыть", tw = "關閉")) } },
        title = { Text(tr("🎵 로비 음악", "🎵 Lobby music", ja = "🎵 ロビーの音楽", zh = "🎵 大厅音乐", th = "🎵 เพลงล็อบบี้", vi = "🎵 Nhạc sảnh", id = "🎵 Musik lobi", hi = "🎵 लॉबी संगीत", ar = "🎵 موسيقى الردهة", es = "🎵 Música del vestíbulo", fr = "🎵 Musique du lobby", de = "🎵 Lobbymusik", pt = "🎵 Música do lobby", ru = "🎵 Музыка лобби", tw = "🎵 大廳音樂"), fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    tr("산 캐릭터의 음악을 로비에서 들을 수 있어요. 눌러서 바로 들어 보세요!", "Play any character's song you own in the lobby. Tap to listen!",
                        ja = "買ったキャラの曲をロビーで流せるよ。タップですぐ聞ける！", zh = "可以在大厅播放已拥有角色的音乐，点一下就能听！", th = "เปิดเพลงของตัวละครที่มีในล็อบบี้ได้ แตะเพื่อฟัง!", vi = "Phát nhạc của nhân vật bạn có ở sảnh. Chạm để nghe!", id = "Putar lagu karakter milikmu di lobi. Ketuk untuk dengar!", hi = "अपने किसी भी किरदार का गाना लॉबी में बजाएँ। सुनने के लिए दबाएँ!", ar = "شغّل في الردهة أغنية أي شخصية تملكها. اضغط للاستماع!", es = "Pon en el vestíbulo la canción de cualquier personaje que tengas. ¡Toca para escuchar!", fr = "Joue dans le lobby la musique de n’importe quel perso que tu possèdes. Touche pour écouter !", de = "Spiele in der Lobby den Song jeder Figur, die du hast. Tippe zum Anhören!", pt = "Toque no lobby a música de qualquer personagem que você tem. Toque para ouvir!", ru = "Включайте в лобби песню любого вашего персонажа. Нажмите, чтобы послушать!", tw = "可以在大廳播放已擁有角色的音樂，點一下就能聽！"),
                    fontSize = 13.sp, color = Ui.text.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(8.dp))
                options.forEach { (id, label) ->
                    val a = id?.let { if (it == "CAT") null else Animal.of(it) }
                    val unlocked = id == null || id == "CAT" || ownsMusic(p, a)
                    val on = choice == id || (choice == null && id == null)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (on) Ui.primary.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable(enabled = unlocked) { com.bubble.game.audio.Music.chooseLobby(id) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, modifier = Modifier.weight(1f), color = if (unlocked) Ui.text else Ui.text.copy(alpha = 0.4f), fontWeight = if (on) FontWeight.Black else FontWeight.Normal)
                        Text(
                            when {
                                on -> "▶"
                                unlocked -> ""
                                else -> tr("🔒 상점", "🔒 Shop", ja = "🔒 ショップ", zh = "🔒 商店", th = "🔒 ร้านค้า", vi = "🔒 Cửa hàng", id = "🔒 Toko", hi = "🔒 दुकान", ar = "🔒 المتجر", es = "🔒 Tienda", fr = "🔒 Boutique", de = "🔒 Shop", pt = "🔒 Loja", ru = "🔒 Магазин", tw = "🔒 商店")
                            },
                            color = if (on) Ui.primaryDark else Ui.text.copy(alpha = 0.45f), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
    )
}

/**
 * 로비에서 장착할 수 있는 캐릭터 (null = 기본 햄스터): 산 스킨 · 해금한 유니콘.
 * ⏱ 시계 햄스터는 장착이 아니라 따로 "적용" ([CharacterPicker] 아래 칸).
 * 세계관상 나는 늘 햄스터라 기본과 "무료 햄스터"가 같은 모습이어서 기본 하나만 보여줌. 🐧 펭귄은 판매 중단.
 */
internal fun equippable(p: com.bubble.game.data.Profile): List<Animal?> =
    listOf<Animal?>(null) +
        Animal.entries.filter { it.cosmetic && !it.retired && it in p.skins } +
        Animal.entries.filter { it.rankOnly && p.score >= it.rankMin }

/** 🐾 캐릭터 바꾸기: 가진 캐릭터 목록에서 골라 바로 바꾸기 (로비 캐릭터 → 설명 팝업 [CharacterInfo] → 여기) */
@Composable
private fun CharacterPicker(
    p: com.bubble.game.data.Profile,
    busy: Boolean,
    onPick: (Animal?) -> Unit,
    onClock: (Animal?) -> Unit,
    onShop: () -> Unit,
    onClose: () -> Unit,
) {
    val list = equippable(p)
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(tr("닫기", "Close", ja = "閉じる", zh = "关闭", th = "ปิด", vi = "Đóng", id = "Tutup", hi = "बंद करें", ar = "إغلاق", es = "Cerrar", fr = "Fermer", de = "Schließen", pt = "Fechar", ru = "Закрыть", tw = "關閉")) } },
        dismissButton = { TextButton(onClick = onShop) { Text(tr("🛒 상점 가기", "🛒 Go to shop", ja = "🛒 ショップへ", zh = "🛒 去商店", th = "🛒 ไปร้านค้า", vi = "🛒 Tới cửa hàng", id = "🛒 Ke toko", hi = "🛒 दुकान पर जाएँ", ar = "🛒 اذهب إلى المتجر", es = "🛒 Ir a la tienda", fr = "🛒 Aller à la boutique", de = "🛒 Zum Shop", pt = "🛒 Ir à loja", ru = "🛒 В магазин", tw = "🛒 去商店"), color = Ui.accent, fontWeight = FontWeight.Bold) } },
        title = { Text(tr("🐾 캐릭터 바꾸기", "🐾 Change character", ja = "🐾 キャラを変える", zh = "🐾 更换角色", th = "🐾 เปลี่ยนตัวละคร", vi = "🐾 Đổi nhân vật", id = "🐾 Ganti karakter", hi = "🐾 किरदार बदलें", ar = "🐾 تغيير الشخصية", es = "🐾 Cambiar personaje", fr = "🐾 Changer de perso", de = "🐾 Figur wechseln", pt = "🐾 Trocar personagem", ru = "🐾 Сменить персонажа", tw = "🐾 更換角色"), fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    tr("눌러서 바로 바꿔요", "Tap one to switch", ja = "タップですぐ変更", zh = "点一下就能更换", th = "แตะเพื่อเปลี่ยน", vi = "Chạm để đổi", id = "Ketuk untuk ganti", hi = "बदलने के लिए किसी एक को दबाएँ", ar = "اضغط على واحدة للتبديل", es = "Toca uno para cambiar", fr = "Touche-en un pour changer", de = "Tippe zum Wechseln auf eine", pt = "Toque em um para trocar", ru = "Нажмите, чтобы сменить", tw = "點一下就能更換"),
                    fontSize = 13.sp, color = Ui.text.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(8.dp))
                list.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { a ->
                            val on = p.equipped == a || (a == null && (p.equipped == null || p.equipped == Animal.HAMSTER))
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(vertical = 4.dp)
                                    .background(if (on) Ui.primary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                    .border(if (on) 2.dp else 1.dp, if (on) Ui.primary else Ui.text.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                    .clickable(enabled = !busy && !on) { onPick(a) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Critter(Side.HAMSTER, Modifier.size(56.dp), skin = a, happy = on, ribbons = if (a == Animal.RABBIT) p.winStreak.coerceIn(0, Shop.RABBIT_MAX_RIBBONS) else 0)
                                Text(
                                    a?.label ?: tr("기본 햄스터", "Basic hamster", ja = "ふつうのハムスター", zh = "基础仓鼠", th = "แฮมสเตอร์พื้นฐาน", vi = "Hamster cơ bản", id = "Hamster dasar", hi = "साधारण हैम्स्टर", ar = "هامستر عادي", es = "Hámster básico", fr = "Hamster de base", de = "Standardhamster", pt = "Hamster básico", ru = "Обычный хомяк", tw = "基礎倉鼠"),
                                    fontSize = 12.sp, fontWeight = if (on) FontWeight.Black else FontWeight.SemiBold, color = Ui.text,
                                    textAlign = TextAlign.Center, maxLines = 2, lineHeight = 14.sp,
                                )
                                if (on) {
                                    Text(tr("✅ 장착 중", "✅ Equipped", ja = "✅ 装備中", zh = "✅ 已装备", th = "✅ ใส่อยู่", vi = "✅ Đang dùng", id = "✅ Dipakai", hi = "✅ लगाया हुआ", ar = "✅ مُجهَّز", es = "✅ Equipado", fr = "✅ Équipé", de = "✅ Ausgerüstet", pt = "✅ Equipado", ru = "✅ Надето", tw = "✅ 已裝備"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Ui.primaryDark)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                ClockPickerRow(p, busy, onClock)
                Spacer(Modifier.height(10.dp))
                Text(
                    tr("📖 캐릭터별 상세 설명은 상점에서 볼 수 있어요", "📖 See each character's details in the shop", ja = "📖 キャラごとの詳しい説明はショップで見られるよ", zh = "📖 各角色的详细说明可在商店查看", th = "📖 ดูรายละเอียดตัวละครในร้านค้า", vi = "📖 Xem chi tiết nhân vật trong cửa hàng", id = "📖 Lihat detail karakter di toko", hi = "📖 हर किरदार की जानकारी दुकान में देखें", ar = "📖 اطّلع على تفاصيل كل شخصية في المتجر", es = "📖 Mira los detalles de cada personaje en la tienda", fr = "📖 Vois les détails de chaque perso dans la boutique", de = "📖 Details zu jeder Figur findest du im Shop", pt = "📖 Veja os detalhes de cada personagem na loja", ru = "📖 Подробности о каждом персонаже — в магазине", tw = "📖 各角色的詳細說明可在商店查看"),
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.accent, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

/** 👆 로비 캐릭터를 누르면: 지금 장착한 캐릭터의 설명 팝업. [캐릭터 바꾸기] → [CharacterPicker] */
@Composable
private fun CharacterInfo(
    p: com.bubble.game.data.Profile,
    onChange: () -> Unit,
    onShop: () -> Unit,
    onClose: () -> Unit,
) {
    // 기본 햄스터(장착 없음 · 무료 햄스터)는 null
    val a = p.equipped.shownSkin()?.takeUnless { it == Animal.HAMSTER }
    val clock = p.clock?.takeIf { p.animalCount(it) > 0 }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {
            Button(onClick = onChange, shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Ui.primary)) {
                Text(HeroText.change, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            Row {
                if (a == null) TextButton(onClick = onShop) { Text(HeroText.shop) }
                TextButton(onClick = onClose) { Text(HeroText.close) }
            }
        },
        title = { Text(HeroText.title, fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Critter(
                    Side.HAMSTER, Modifier.size(140.dp), skin = a, happy = true,
                    ribbons = if (a == Animal.RABBIT) p.winStreak.coerceIn(0, Shop.RABBIT_MAX_RIBBONS) else 0,
                )
                Text(a?.label ?: HeroText.basicName, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Ui.text, textAlign = TextAlign.Center)
                Text(HeroText.equipped, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.primaryDark)
                Spacer(Modifier.height(10.dp))
                Text(heroDesc(a, p), fontSize = 14.sp, color = Ui.text, lineHeight = 20.sp, modifier = Modifier.fillMaxWidth())
                if (clock != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        ClockText.lobbyBadge(clock.label, p.animalCount(clock)),
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC77700),
                        modifier = Modifier.background(Color(0xFFFFF3C4), RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        },
    )
}

/** 내 캐릭터 설명 팝업 글: 상점 카드와 같은 설명 (효과 + 공격 흔적) */
private fun heroDesc(a: Animal?, p: com.bubble.game.data.Profile): String = when {
    a == null -> HeroText.basicDesc
    a.rankOnly -> unicornDesc(p, a.rankMin) + "\n" + markDesc(a)
    else -> skinDesc(a, p) + "\n" + markDesc(a)
}

/**
 * ⏱ 캐릭터 고르기 창 아래: 가진 시계 햄스터를 1개만 "적용" (장착 캐릭터와 따로, 다시 누르면 해제).
 * 가진 게 없으면 안 보임.
 */
@Composable
private fun ClockPickerRow(p: com.bubble.game.data.Profile, busy: Boolean, onClock: (Animal?) -> Unit) {
    val clocks = Animal.entries.filter { it.consumable && p.animalCount(it) > 0 }
    if (clocks.isEmpty()) return
    Spacer(Modifier.height(12.dp))
    Text(ClockText.pickerTitle, fontSize = 14.sp, fontWeight = FontWeight.Black, color = Ui.text)
    Text(ClockText.pickerHint, fontSize = 12.sp, color = Ui.text.copy(alpha = 0.7f))
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        clocks.forEach { a ->
            val on = p.clock == a
            Column(
                Modifier
                    .weight(1f)
                    .background(if (on) Color(0xFFFFF3C4) else Color.White.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .border(if (on) 2.dp else 1.dp, if (on) Color(0xFFFFC94D) else Ui.text.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .clickable(enabled = !busy) { onClock(if (on) null else a) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Critter(Side.HAMSTER, Modifier.size(48.dp), skin = a, happy = on)
                Text(a.label, fontSize = 11.sp, fontWeight = if (on) FontWeight.Black else FontWeight.SemiBold, color = Ui.text, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp)
                Text(
                    if (on) ClockText.applied else "×${p.animalCount(a)}",
                    fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = if (on) Color(0xFFC77700) else Ui.text.copy(alpha = 0.6f),
                )
            }
        }
        repeat(3 - clocks.size) { Spacer(Modifier.weight(1f)) }
    }
}

/** 상점: 산 캐릭터의 음악을 로비 음악으로 (한 번 더 누르면 기본 곡으로) */
@Composable
private fun LobbyMusicButton(a: Animal) {
    val on = com.bubble.game.audio.Music.lobbyChoice == a.name
    TextButton(onClick = { com.bubble.game.audio.Music.chooseLobby(if (on) null else a.name) }) {
        Text(
            if (on) tr("🎵 로비에서 재생 중 · 기본 곡으로", "🎵 Playing in lobby · back to default", ja = "🎵 ロビーで再生中 · いつもの曲に戻す", zh = "🎵 大厅播放中 · 换回默认", th = "🎵 กำลังเล่นในล็อบบี้ · กลับเป็นค่าเริ่มต้น", vi = "🎵 Đang phát ở sảnh · về mặc định", id = "🎵 Diputar di lobi · kembali ke bawaan", hi = "🎵 लॉबी में बज रहा है · डिफ़ॉल्ट पर लौटें", ar = "🎵 تُشغَّل في الردهة · العودة إلى الافتراضي", es = "🎵 Sonando en el vestíbulo · volver a la predeterminada", fr = "🎵 Joue dans le lobby · revenir à celle par défaut", de = "🎵 Läuft in der Lobby · zurück zum Standard", pt = "🎵 Tocando no lobby · voltar ao padrão", ru = "🎵 Играет в лобби · вернуть стандартную", tw = "🎵 大廳播放中 · 換回預設")
            else tr("🎵 이 캐릭터 음악을 로비에서 듣기", "🎵 Use this song in the lobby", ja = "🎵 この曲をロビーで流す", zh = "🎵 在大厅播放这首", th = "🎵 ใช้เพลงนี้ในล็อบบี้", vi = "🎵 Dùng nhạc này ở sảnh", id = "🎵 Pakai lagu ini di lobi", hi = "🎵 यह गाना लॉबी में लगाएँ", ar = "🎵 استخدم هذه الأغنية في الردهة", es = "🎵 Usar esta canción en el vestíbulo", fr = "🎵 Utiliser cette musique dans le lobby", de = "🎵 Diesen Song in der Lobby nutzen", pt = "🎵 Usar esta música no lobby", ru = "🎵 Включить эту песню в лобби", tw = "🎵 在大廳播放這首"),
            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (on) Ui.primaryDark else Ui.accent,
        )
    }
}

/** 🔊/🔇 배경음악 켜고 끄기 */
@Composable
private fun MusicToggle() {
    val on = com.bubble.game.audio.Music.enabled
    Text(
        if (on) "🔊" else "🔇", fontSize = 18.sp,
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
            .clickable { com.bubble.game.audio.Music.toggle() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun BubbleApp(vm: AppViewModel) {
    val screen by vm.screen.collectAsState()
    // 🎵 배경음악: 게임 중엔 내 캐릭터 곡, 그 밖엔 로비 곡
    val gameNow by vm.game.collectAsState()
    val lobbyNow by vm.lobby.collectAsState()
    val track = when {
        // 🌈 독립 엔딩 전용 곡
        lobbyNow.landEnding && (screen == Screen.Shop || screen == Screen.Lobby) -> com.bubble.game.R.raw.bgm_ending
        else -> when (screen) {
        // 나는 늘 햄스터
        Screen.Game -> com.bubble.game.audio.Music.gameTrack(gameNow.mySkin.shownSkin(), Side.HAMSTER)
        is Screen.Matching, is Screen.FriendWait -> com.bubble.game.audio.Music.matching
        else -> com.bubble.game.audio.Music.lobbyTrack { a -> ownsMusic(lobbyNow.profile, a) }
        }
    }
    LaunchedEffect(track) { com.bubble.game.audio.Music.play(track) }
    // 아랍어는 오른쪽에서 왼쪽으로
    val direction = if (Lang.current.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
    BubbleBackground {
        AnimatedContent(
            targetState = screen,
            contentKey = { it::class },
            transitionSpec = { (fadeIn(tween(350)) + scaleIn(initialScale = 0.96f)) togetherWith fadeOut(tween(200)) },
            label = "screen",
        ) { s ->
            when (s) {
                Screen.Lobby -> LobbyScreen(vm)
                is Screen.Matching -> MatchingScreen(s.startedAt, onCancel = vm::cancelMatching)
                is Screen.FriendWait -> FriendWaitScreen(s.code, s.startedAt, s.target, s.waitMs, onCancel = vm::cancelFriendBattle)
                Screen.Game -> GameScreen(vm)
                Screen.Shop -> ShopScreen(vm)
            }
        }
        val lobby by vm.lobby.collectAsState()
        // 🔁 상점에서도 뒤에서 사람 상대를 찾는 중이면 아래에 작게 (로비는 랜덤 매칭 버튼 바로 위, 대전 화면은 위쪽 줄에)
        lobby.bgMatchUntil?.let { until ->
            if (screen == Screen.Shop) {
                Box(Modifier.fillMaxSize().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 10.dp), contentAlignment = Alignment.BottomCenter) {
                    BackgroundMatchChip(until, onCancel = vm::stopBackgroundMatch, modifier = Modifier.shadow(4.dp, RoundedCornerShape(50)).background(Color.White, RoundedCornerShape(50)))
                }
            }
        }
        // ⚔️ 친구·최근 상대가 보낸 대전 요청 (로비에 있을 때만)
        if (screen == Screen.Lobby) {
            lobby.challenges.firstOrNull { it.expiresAt > System.currentTimeMillis() }?.let { c ->
                androidx.compose.runtime.key(c.code) {
                    ChallengePopup(c, onAccept = { vm.acceptChallenge(c) }, onDecline = { vm.declineChallenge(c) })
                }
            }
        }
        // 🎁 친구가 준 선물: 여러 명이 줬어도 팝업은 하나 (설정에서 끄면 친구 목록에서만 받기)
        val gifts = lobby.social?.pendingGifts.orEmpty()
        val prologueOn by vm.prologue.collectAsState()
        if (screen == Screen.Lobby && lobby.giftPopupOn && !lobby.giftPopupClosed && gifts.isNotEmpty() &&
            lobby.challenges.none { it.expiresAt > System.currentTimeMillis() } &&
            lobby.welcome == null && !lobby.landEnding && !prologueOn && lobby.rankUpScore == null
        ) {
            GiftPopup(gifts, busy = lobby.socialBusy, onClaim = vm::claimGifts, onClose = vm::closeGiftPopup, onTurnOff = { vm.setGiftPopup(false) })
        }
        val rankUp = lobby.rankUpScore
        if (rankUp != null && screen == Screen.Lobby) RankUpCelebration(rankUp, onDismiss = vm::dismissRankUp)
        lobby.rankDown?.let { (from, score) ->
            if (screen == Screen.Lobby) RankDownNotice(from, score, onDismiss = vm::dismissRankDown)
        }
        val checkin = lobby.checkin
        androidx.compose.animation.AnimatedVisibility(
            checkin != null && screen == Screen.Lobby,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(250)),
        ) {
            // 사라지는 동안에도 마지막 내용을 보여줌
            val last = remember { mutableStateOf(checkin) }
            if (checkin != null) last.value = checkin
            last.value?.let { CheckinCelebration(it.day, it.coins, it.potion, panda = it.panda, harvest = it.harvest, sebae = it.sebae, onDismiss = vm::dismissCheckin) }
        }
        val mission = lobby.mission
        androidx.compose.animation.AnimatedVisibility(
            mission != null && screen == Screen.Lobby,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(250)),
        ) {
            val last = remember { mutableStateOf(mission) }
            if (mission != null) last.value = mission
            last.value?.let { MissionCelebration(it.label, it.coins, onDismiss = vm::dismissMission) }
        }
        // 🌈 독립 엔딩 / 📜 프롤로그 (전체 화면, 가장 위)
        if (lobby.landEnding && (screen == Screen.Shop || screen == Screen.Lobby)) {
            LandEnding(lobby.profile?.name, onDismiss = vm::dismissLandEnding, wins = lobby.profile?.wins, landAt = lobby.profile?.landAt)
        }
        val prologue by vm.prologue.collectAsState()
        if (prologue && screen == Screen.Lobby) PrologueScreen(onDone = vm::finishPrologue, onSkip = vm::skipPrologue, onPage = vm::onProloguePage)
    }
    }
}

/**
 * 🔁 AI 대전·로비·상점에 있는 동안 뒤에서 사람 상대를 찾는 중 표시: 남은 시간 + ✕(그만 찾기).
 * [compact]면 대전 화면 위쪽 줄에 들어가는 작은 모양.
 */
@Composable
internal fun BackgroundMatchChip(until: Long, onCancel: () -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) { while (true) { now = System.currentTimeMillis(); delay(1_000) } }
    val left = ((until - now) / 1000).coerceAtLeast(0)
    val t = rememberInfiniteTransition(label = "bgMatch")
    val glow by t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "glow")
    val label = if (compact) {
        tr("🔍 사람 찾는 중", "🔍 Finding player", zh = "🔍 找真人中", hi = "🔍 खिलाड़ी खोज रहे", es = "🔍 Buscando rival", fr = "🔍 Recherche", ar = "🔍 نبحث عن لاعب",
            de = "🔍 Suche Spieler", pt = "🔍 Buscando rival", ru = "🔍 Ищем игрока", ja = "🔍 人を探し中", th = "🔍 กำลังหาผู้เล่น", vi = "🔍 Đang tìm người", id = "🔍 Cari pemain", tw = "🔍 找真人中")
    } else {
        tr("🔍 AI랑 노는 동안 사람 상대를 찾고 있어요", "🔍 Still looking for a real opponent", zh = "🔍 仍在寻找真人对手", hi = "🔍 असली विरोधी अब भी खोज रहे हैं",
            es = "🔍 Seguimos buscando un rival real", fr = "🔍 On cherche toujours un vrai adversaire", ar = "🔍 ما زلنا نبحث عن خصم حقيقي", de = "🔍 Suche weiter nach echtem Gegner",
            pt = "🔍 Ainda procurando um rival de verdade", ru = "🔍 Всё ещё ищем живого соперника", ja = "🔍 人の相手をさがし中", th = "🔍 ยังหาคู่แข่งตัวจริงอยู่", vi = "🔍 Vẫn đang tìm đối thủ thật", id = "🔍 Masih mencari lawan sungguhan", tw = "🔍 仍在尋找真人對手")
    }
    Row(
        modifier
            .background(Ui.accent.copy(alpha = 0.18f + 0.12f * glow), RoundedCornerShape(50))
            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = if (compact) 12.sp else 13.sp, fontWeight = FontWeight.Bold, color = Ui.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Spacer(Modifier.width(6.dp))
        Text("%d:%02d".format(left / 60, left % 60), fontSize = if (compact) 12.sp else 13.sp, fontWeight = FontWeight.Black, color = Ui.accent)
        Text(
            "✕", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.7f),
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onCancel).padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

// ======================= 로비 (대기방) =======================

@Composable
private fun LobbyScreen(vm: AppViewModel) {
    val ui by vm.lobby.collectAsState()
    var showRules by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var showRanks by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showAdmin by remember { mutableStateOf(false) }
    var showOnline by remember { mutableStateOf(false) }
    var showMusic by remember { mutableStateOf(false) }
    if (showMusic) MusicPicker(ui.profile) { showMusic = false }
    var showCharacters by remember { mutableStateOf(false) }
    var showHeroInfo by remember { mutableStateOf(false) }
    ui.profile?.let { p ->
        if (showHeroInfo) CharacterInfo(
            p,
            onChange = { showHeroInfo = false; showCharacters = true },
            onShop = { showHeroInfo = false; vm.openShop() },
            onClose = { showHeroInfo = false },
        )
        if (showCharacters) CharacterPicker(
            p, busy = ui.shopBusy,
            onPick = { a -> vm.equip(a); showCharacters = false },
            onClock = vm::applyClock,
            onShop = { showCharacters = false; vm.openShop() },
            onClose = { showCharacters = false },
        )
    }
    var tutorialAsked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var cardOf by remember { mutableStateOf<RankedPlayer?>(null) }
    cardOf?.let { c ->
        val mine = c.uid == ui.profile?.uid
        PlayerCardDialog(
            c, me = mine,
            actions = {
                // 🚩 신고 · 🚫 차단 (내 카드에는 없음)
                if (!mine) PlayerActionsMenu(
                    vm, c.uid, c.name,
                    label = com.bubble.game.i18n.tr("🚩 신고 · 🚫 차단", "🚩 Report · 🚫 Block", zh = "🚩 举报 · 🚫 屏蔽", es = "🚩 Denunciar · 🚫 Bloquear",
                        fr = "🚩 Signaler · 🚫 Bloquer", de = "🚩 Melden · 🚫 Blockieren", pt = "🚩 Denunciar · 🚫 Bloquear", ru = "🚩 Жалоба · 🚫 Блок", ja = "🚩 通報 · 🚫 ブロック",
                        hi = "🚩 रिपोर्ट · 🚫 ब्लॉक", ar = "🚩 إبلاغ · 🚫 حظر", th = "🚩 รายงาน · 🚫 บล็อก", vi = "🚩 Báo cáo · 🚫 Chặn", id = "🚩 Laporkan · 🚫 Blokir"),
                    onBlocked = { cardOf = null },
                )
            },
        ) { cardOf = null }
    }

    // 🌐 언어를 바꾸면 이전 언어의 안내 문구는 지움 (처음 한 번은 건너뜀)
    val langNow = com.bubble.game.i18n.Lang.current
    var langSeen by remember { mutableStateOf(langNow) }
    LaunchedEffect(langNow) { if (langNow != langSeen) { langSeen = langNow; vm.clearLobbyMessages() } }

    // 🧭 로비 메뉴 팝업들
    var showRanking by remember { mutableStateOf(false) }
    var showFriends by remember { mutableStateOf(false) }
    var showDaily by remember { mutableStateOf(false) }
    var showStarter by remember { mutableStateOf(false) }
    var showAi by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val adventure by vm.adventure.collectAsState()
    // 축하 화면·대전 요청 같은 전체 화면 알림은 팝업(Dialog)보다 아래에 그려지므로, 그동안은 팝업을 잠깐 숨김 (닫히면 다시 보임)
    val prologueOn by vm.prologue.collectAsState()
    val overlayOn = ui.checkin != null || ui.mission != null || ui.rankUpScore != null || ui.rankDown != null ||
        ui.landEnding || prologueOn || ui.challenges.any { it.expiresAt > System.currentTimeMillis() } ||
        (ui.giftPopupOn && !ui.giftPopupClosed && !ui.social?.pendingGifts.isNullOrEmpty())
    val p = ui.profile
    val canPlayOnline = ui.onlineAvailable && p != null && !ui.needsLogin

    if (!overlayOn && p != null) {
        if (showRanking) LobbyLazyPopup("🏆 " + tr("랭킹", "Ranking", zh = "排行榜", hi = "रैंकिंग", es = "Ranking", fr = "Classement", ar = "الترتيب", de = "Rangliste", pt = "Ranking", ru = "Рейтинг", ja = "ランキング", th = "อันดับ", vi = "Xếp hạng", id = "Peringkat", tw = "排行榜"), onDismiss = { showRanking = false }) {
            val prof = p
            item { RankTabs(ui.weeklyTab, vm::selectRankTab); Spacer(Modifier.height(8.dp)) }
            if (ui.weeklyTab) {
                // 순위 줄은 화면에 보이는 것만 그림 (100줄을 한꺼번에 그리면 반짝이 애니메이션 때문에 폰이 버벅여 터치가 씹힘)
                weeklyRankingItems(ui.weekly, prof.uid, onCard = { cardOf = it }) {
                    PushToggle(ui.pushOn, vm, autoAsk = prof.tutorialSeen && ui.welcome == null)
                }
            } else {
                item {
                    Text(
                        tr("🏆 처음부터 모은 점수(계급 점수) 순위예요", "🏆 Ranked by total score (your rank points)",
                            zh = "🏆 按累计总分（段位分）排名", es = "🏆 Clasificación por puntuación total", fr = "🏆 Classement au score total",
                            de = "🏆 Rangliste nach Gesamtpunkten", pt = "🏆 Ranking pela pontuação total", ru = "🏆 Рейтинг по общему счёту", ja = "🏆 累計スコア（ランク点）の順位", th = "🏆 จัดอันดับตามคะแนนรวม (แต้มระดับของคุณ)", vi = "🏆 Xếp theo tổng điểm (điểm hạng của bạn)", id = "🏆 Diurutkan berdasarkan skor total (poin pangkatmu)", hi = "🏆 कुल स्कोर के हिसाब से रैंकिंग (आपके रैंक अंक)", ar = "🏆 الترتيب حسب مجموع النقاط (نقاط رتبتك)", tw = "🏆 按累計總分（段位分）排名"),
                        fontSize = 11.sp, color = Ui.text.copy(alpha = 0.7f), lineHeight = 15.sp,
                    )
                    Text(
                        tr("🔄 1분마다 갱신 · 이름을 누르면 프로필 카드", "🔄 Updates every minute · tap a name for their card",
                            zh = "🔄 每分钟更新 · 点名字查看名片", es = "🔄 Se actualiza cada minuto · toca un nombre", fr = "🔄 Mis à jour chaque minute · touche un nom",
                            de = "🔄 Jede Minute aktualisiert · Namen antippen", pt = "🔄 Atualiza a cada minuto · toque num nome",
                            ru = "🔄 Обновляется каждую минуту · нажмите на имя", ja = "🔄 1分ごとに更新 · 名前をタップでカード", th = "🔄 อัปเดตทุกนาที · แตะชื่อเพื่อดูการ์ด", vi = "🔄 Cập nhật mỗi phút · chạm tên để xem thẻ", id = "🔄 Diperbarui tiap menit · ketuk nama untuk lihat kartunya", hi = "🔄 हर मिनट अपडेट · कार्ड देखने के लिए नाम दबाएँ", ar = "🔄 يتحدّث كل دقيقة · اضغط على اسم لرؤية بطاقته", tw = "🔄 每分鐘更新 · 點名字查看名片"),
                        fontSize = 11.sp, color = Ui.text.copy(alpha = 0.55f),
                    )
                    Spacer(Modifier.height(6.dp))
                }
                itemsIndexed(ui.leaderboard) { i, row ->
                    val r = row.ranked(i + 1)
                    RankingRow(r, me = row.uid == prof.uid) { cardOf = r }
                }
                // TOP 100 밖이면 내 순위와 위아래 2명
                if (ui.myRank != null && ui.aroundMe.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            tr("📍 내 순위: ${ui.myRank}위", "📍 My rank: #${ui.myRank}", zh = "📍 我的排名：第 ${ui.myRank} 名", hi = "📍 मेरी रैंक: #${ui.myRank}", es = "📍 Mi puesto: #${ui.myRank}", fr = "📍 Mon rang : #${ui.myRank}", ar = "📍 ترتيبي: #${ui.myRank}", de = "📍 Mein Platz: #${ui.myRank}", pt = "📍 Minha posição: #${ui.myRank}", ru = "📍 Моё место: #${ui.myRank}", ja = "📍 自分の順位：${ui.myRank}位", th = "📍 อันดับของฉัน: #${ui.myRank}", vi = "📍 Hạng của tôi: #${ui.myRank}", id = "📍 Peringkatku: #${ui.myRank}", tw = "📍 我的排名：第 ${ui.myRank} 名"),
                            fontWeight = FontWeight.Bold, color = Ui.text,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    items(ui.aroundMe) { row ->
                        val r = row.ranked()
                        RankingRow(r, me = row.uid == prof.uid) { cardOf = r }
                    }
                }
            }
        }
        if (showFriends) FriendsDialog(
            vm, ui,
            header = {
                Button(
                    onClick = { showFriends = false; vm.clearSearch(); vm.startFriendBattle() },
                    enabled = canPlayOnline,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(textAlign = TextAlign.Center, lineHeight = 23.sp, text = tr("👫  친구와 대전", "👫  Battle a Friend", zh = "👫  好友对战", hi = "👫  दोस्त से मुकाबला", es = "👫  Reta a un amigo", fr = "👫  Défier un ami", ar = "👫  تحدَّ صديقًا", de = "👫  Freund herausfordern", pt = "👫  Desafiar um amigo", ru = "👫  Бой с другом", ja = "👫  友だちと対戦", th = "👫  แข่งกับเพื่อน", vi = "👫  Đấu với bạn bè", id = "👫  Tanding dengan Teman", tw = "👫  好友對戰"), fontSize = 19.sp, fontWeight = FontWeight.Black)
                        Text(
                            tr(
                                "링크를 보내 1:1 · 승리 +${OnlineRepository.FRIEND_WIN_POINTS} · 패배 -${OnlineRepository.FRIEND_LOSE_POINTS}",
                                "Send a link, play 1:1 · Win +${OnlineRepository.FRIEND_WIN_POINTS} · Lose -${OnlineRepository.FRIEND_LOSE_POINTS}",
                                zh = "发送链接 1:1 · 胜 +${OnlineRepository.FRIEND_WIN_POINTS} · 负 -${OnlineRepository.FRIEND_LOSE_POINTS}",
                                hi = "लिंक भेजें, 1:1 · जीत +${OnlineRepository.FRIEND_WIN_POINTS} · हार -${OnlineRepository.FRIEND_LOSE_POINTS}",
                                es = "Envía un enlace, 1:1 · Gana +${OnlineRepository.FRIEND_WIN_POINTS} · Pierde -${OnlineRepository.FRIEND_LOSE_POINTS}",
                                fr = "Envoie un lien, 1:1 · Victoire +${OnlineRepository.FRIEND_WIN_POINTS} · Défaite -${OnlineRepository.FRIEND_LOSE_POINTS}",
                                de = "Link senden, 1:1 · Sieg +${OnlineRepository.FRIEND_WIN_POINTS} · Niederlage -${OnlineRepository.FRIEND_LOSE_POINTS}",
                                pt = "Envie um link, 1:1 · Vitória +${OnlineRepository.FRIEND_WIN_POINTS} · Derrota -${OnlineRepository.FRIEND_LOSE_POINTS}",
                                ru = "Отправьте ссылку, 1:1 · Победа +${OnlineRepository.FRIEND_WIN_POINTS} · Поражение -${OnlineRepository.FRIEND_LOSE_POINTS}",
                                ja = "リンクを送って1対1 · 勝ち +${OnlineRepository.FRIEND_WIN_POINTS} · 負け -${OnlineRepository.FRIEND_LOSE_POINTS}", th = "ส่งลิงก์ เล่น 1:1 · ชนะ +${OnlineRepository.FRIEND_WIN_POINTS} · แพ้ -${OnlineRepository.FRIEND_LOSE_POINTS}", vi = "Gửi link, đấu 1:1 · Thắng +${OnlineRepository.FRIEND_WIN_POINTS} · Thua -${OnlineRepository.FRIEND_LOSE_POINTS}", id = "Kirim link, main 1:1 · Menang +${OnlineRepository.FRIEND_WIN_POINTS} · Kalah -${OnlineRepository.FRIEND_LOSE_POINTS}", ar = "أرسل رابطًا والعب 1:1 · فوز +${OnlineRepository.FRIEND_WIN_POINTS} · خسارة -${OnlineRepository.FRIEND_LOSE_POINTS}", tw = "發送連結 1:1 · 勝 +${OnlineRepository.FRIEND_WIN_POINTS} · 負 -${OnlineRepository.FRIEND_LOSE_POINTS}",
                            ),
                            fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 15.sp,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            },
            footer = {
                Spacer(Modifier.height(16.dp))
                RecentBattles(vm, ui)
                Spacer(Modifier.height(12.dp))
                InviteCard(vm, p, ui.shopBusy)
            },
        ) { showFriends = false; vm.clearSearch() }
        adventure?.let { open ->
            LobbyPopup(StageText.title, onDismiss = vm::closeAdventure) {
                Adventure(p, open, enabled = canPlayOnline, onOpen = vm::openAdventure, onStart = vm::startStage)
            }
        }
        if (showDaily) LobbyPopup(tr("✅ 출석 체크 · 🎯 미션", "🗓️ Check-in · 🎯 Missions", zh = "🗓️ 签到 · 🎯 任务", hi = "🗓️ हाज़िरी · 🎯 मिशन", es = "🗓️ Asistencia · 🎯 Misiones", fr = "🗓️ Présence · 🎯 Missions", ar = "🗓️ الحضور · 🎯 المهام", de = "🗓️ Check-in · 🎯 Missionen", pt = "🗓️ Presença · 🎯 Missões", ru = "🗓️ Отметка · 🎯 Миссии", ja = "🗓️ 出席 · 🎯 ミッション", th = "🗓️ เช็กอิน · 🎯 ภารกิจ", vi = "🗓️ Điểm danh · 🎯 Nhiệm vụ", id = "🗓️ Absen · 🎯 Misi", tw = "🗓️ 簽到 · 🎯 任務"), onDismiss = { showDaily = false }) {
            DailyCard(vm, p, ui.shopBusy)
        }
        if (showStarter && !p.starterPack) LobbyPopup("🎁 " + tr("선물", "Gift", zh = "礼包", hi = "उपहार", es = "Regalo", fr = "Cadeau", ar = "هدية", de = "Geschenk", pt = "Presente", ru = "Подарок", ja = "プレゼント", th = "ของขวัญ", vi = "Quà", id = "Hadiah", tw = "禮包"), onDismiss = { showStarter = false }) {
            StarterPackCard(vm, ui.shopBusy)
        }
    }
    if (!overlayOn && showAi) LobbyPopup(tr("🤖  AI 대전", "🤖  AI Battle", zh = "🤖  AI 对战", hi = "🤖  AI मुकाबला", es = "🤖  Batalla contra IA", fr = "🤖  Combat contre l’IA", ar = "🤖  معركة ضد الذكاء الاصطناعي", de = "🤖  KI-Duell", pt = "🤖  Batalha contra IA", ru = "🤖  Бой с ИИ", ja = "🤖  AI対戦", th = "🤖  แข่งกับ AI", vi = "🤖  Đấu với AI", id = "🤖  Laga AI", tw = "🤖  AI 對戰"), onDismiss = { showAi = false }) {
        // 난이도마다 버튼 아래에 승·패 점수와 턴 시간을 세로로 맞춰 표시
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiLevel.entries.forEach { lv ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    OutlinedButton(
                        onClick = { showAi = false; vm.startAiGame(lv) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    ) { Text(lv.label, color = Ui.accent, maxLines = 1, softWrap = false, fontSize = 14.sp) }
                    Spacer(Modifier.height(4.dp))
                    if (ui.profile != null) {
                        Text(
                            "🏆 +${lv.winPoints}   💔 ${if (lv.losePoints == 0) "0" else lv.losePoints}",
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.8f),
                            maxLines = 1, softWrap = false,
                        )
                    }
                    Text(
                        "⏱ " + tr("${lv.turnSec}초", "${lv.turnSec}s", zh = "${lv.turnSec}秒", hi = "${lv.turnSec}से",
                            ar = "${lv.turnSec}ث", ru = "${lv.turnSec}с", ja = "${lv.turnSec}秒", th = "${lv.turnSec} วิ", vi = "${lv.turnSec}s", id = "${lv.turnSec} dtk", es = "${lv.turnSec} s", fr = "${lv.turnSec} s", de = "${lv.turnSec} s", pt = "${lv.turnSec} s", tw = "${lv.turnSec}秒"),
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ui.accent, maxLines = 1,
                    )
                }
            }
        }
        // 🔍 사람 찾는 중에도 로비에서 고른 AI 판은 감점 (매칭에서 넘어온 판과 그 "한 판 더"만 감점 없음)
        if (ui.profile != null && ui.bgMatchUntil != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                tr("🔍 사람 찾는 중이어도 여기서 고른 AI 판은 지면 감점돼요", "🔍 Even while searching, AI games picked here cost points if you lose", zh = "🔍 即使正在寻找真人，在这里选的 AI 对战输了也会扣分", hi = "🔍 खोज के दौरान भी यहाँ चुना AI गेम हारने पर अंक कटेंगे", es = "🔍 Aunque sigas buscando, las partidas contra la IA elegidas aquí restan puntos si pierdes", fr = "🔍 Même pendant la recherche, les parties contre l’IA choisies ici coûtent des points en cas de défaite", ar = "🔍 حتى أثناء البحث، تُخصم النقاط عند خسارة مباريات الذكاء الاصطناعي التي تختارها هنا", de = "🔍 Auch während der Suche kosten hier gewählte KI-Partien bei Niederlage Punkte", pt = "🔍 Mesmo durante a busca, partidas contra a IA escolhidas aqui tiram pontos se você perder", ru = "🔍 Даже во время поиска за поражение в выбранной здесь игре с ИИ снимаются очки", ja = "🔍 人をさがしている間でも、ここで選んだAI対戦は負けると減点されます", th = "🔍 แม้กำลังหาผู้เล่น เกม AI ที่เลือกตรงนี้แพ้ก็เสียแต้ม", vi = "🔍 Kể cả khi đang tìm, trận AI chọn ở đây thua vẫn bị trừ điểm", id = "🔍 Meski sedang mencari, laga AI yang dipilih di sini tetap mengurangi poin jika kalah", tw = "🔍 即使正在尋找真人，在這裡選的 AI 對戰輸了也會扣分"),
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ui.danger,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
        if (ui.profile == null) {
            Spacer(Modifier.height(4.dp))
            Text(
                tr("로그인하면 AI 대전도 점수가 걸려요", "Sign in to earn points in AI battles too", zh = "登录后 AI 对战也能得分",
                    hi = "साइन इन करें, AI मुकाबलों में भी अंक मिलेंगे", es = "Inicia sesión para ganar puntos también contra la IA",
                    fr = "Connecte-toi pour gagner des points contre l’IA aussi", ar = "سجّل الدخول لتكسب نقاطًا في معارك الذكاء الاصطناعي أيضًا",
                    de = "Melde dich an, um auch gegen die KI Punkte zu sammeln", pt = "Entre para ganhar pontos também contra a IA",
                    ru = "Войдите, чтобы получать очки и в боях с ИИ", ja = "ログインするとAI対戦でもポイントがもらえます", th = "เข้าสู่ระบบเพื่อรับแต้มจากการแข่งกับ AI ด้วย", vi = "Đăng nhập để nhận điểm cả khi đấu AI", id = "Masuk untuk dapat poin juga di laga AI", tw = "登入後 AI 對戰也能得分"),
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ui.text.copy(alpha = 0.7f),
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (!overlayOn && showSettings) LobbyPopup("⚙️ " + tr("설정", "Settings", zh = "设置", hi = "सेटिंग्स", es = "Ajustes", fr = "Réglages", ar = "الإعدادات", de = "Einstellungen", pt = "Ajustes", ru = "Настройки", ja = "設定", th = "ตั้งค่า", vi = "Cài đặt", id = "Pengaturan", tw = "設定"), onDismiss = { showSettings = false }) {
        // 좁은 화면·긴 언어에서는 다음 줄로 넘어감
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = { showSettings = false; showRules = true }) { Text(tr("📖 게임 규칙 보기", "📖 How to play", zh = "📖 游戏规则", hi = "📖 कैसे खेलें", es = "📖 Cómo jugar", fr = "📖 Règles du jeu", ar = "📖 طريقة اللعب", de = "📖 Spielregeln", pt = "📖 Como jogar", ru = "📖 Как играть", ja = "📖 遊び方", th = "📖 วิธีเล่น", vi = "📖 Cách chơi", id = "📖 Cara bermain", tw = "📖 遊戲規則"), color = Ui.text) }
            // 📜 프롤로그 다시 보기
            TextButton(onClick = { showSettings = false; vm.showPrologue() }) { Text(tr("📜 이야기", "📜 Story", zh = "📜 故事", ja = "📜 ストーリー", th = "📜 เรื่องราว", vi = "📜 Câu chuyện", id = "📜 Cerita", hi = "📜 कहानी", ar = "📜 القصة", es = "📜 Historia", fr = "📜 Histoire", de = "📜 Geschichte", pt = "📜 História", ru = "📜 История", tw = "📜 故事"), color = Ui.text) }
            // 🎓 튜토리얼 (보상을 아직 안 받았으면 🎁 표시)
            TextButton(onClick = { showSettings = false; vm.startTutorial() }) {
                Text(
                    tr("🎮 튜토리얼", "🎮 Tutorial", zh = "🎮 教程", ja = "🎮 チュートリアル", th = "🎮 บทสอน", vi = "🎮 Hướng dẫn", id = "🎮 Tutorial", hi = "🎮 ट्यूटोरियल", ar = "🎮 الدرس التعليمي", es = "🎮 Tutorial", fr = "🎮 Tutoriel", de = "🎮 Tutorial", pt = "🎮 Tutorial", ru = "🎮 Обучение", tw = "🎮 教學") + if (ui.profile?.tutorialDone == false) " 🎁" else "",
                    color = Ui.accent, fontWeight = FontWeight.Bold,
                )
            }
        }
        if (p != null) {
            Spacer(Modifier.height(8.dp))
            Row {
                TextButton(onClick = { showSettings = false; renaming = true }) { Text(tr("✏️ 닉네임 바꾸기", "✏️ Change nickname", zh = "✏️ 修改昵称", hi = "✏️ निकनेम बदलें", es = "✏️ Cambiar apodo", fr = "✏️ Changer de pseudo", ar = "✏️ تغيير اللقب", de = "✏️ Spitznamen ändern", pt = "✏️ Mudar apelido", ru = "✏️ Сменить ник", ja = "✏️ ニックネーム変更", th = "✏️ เปลี่ยนชื่อเล่น", vi = "✏️ Đổi biệt danh", id = "✏️ Ganti nama panggilan", tw = "✏️ 修改暱稱"), color = Ui.accent) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showSettings = false; vm.signOut() }) { Text(tr("로그아웃", "Sign out", zh = "退出登录", hi = "साइन आउट", es = "Cerrar sesión", fr = "Se déconnecter", ar = "تسجيل الخروج", de = "Abmelden", pt = "Sair", ru = "Выйти", ja = "ログアウト", th = "ออกจากระบบ", vi = "Đăng xuất", id = "Keluar", tw = "登出"), color = Ui.text.copy(alpha = 0.6f)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    tr("계정 삭제", "Delete account", zh = "删除账号", hi = "खाता हटाएँ", es = "Eliminar cuenta", fr = "Supprimer le compte", ar = "حذف الحساب", de = "Konto löschen", pt = "Excluir conta", ru = "Удалить аккаунт", ja = "アカウント削除", th = "ลบบัญชี", vi = "Xóa tài khoản", id = "Hapus akun", tw = "刪除帳號"),
                    fontSize = 12.sp,
                    color = Ui.danger.copy(alpha = 0.7f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showSettings = false; confirmDelete = true }
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                )
            }
        }
        val privacyRequired by AdManager.privacyOptionsRequired.collectAsState()
        if (privacyRequired) {
            val activity = LocalContext.current as Activity
            TextButton(onClick = { showSettings = false; AdManager.showPrivacyOptions(activity) }) {
                Text(tr("🔒 광고 개인정보 설정", "🔒 Ad privacy settings", zh = "🔒 广告隐私设置", hi = "🔒 विज्ञापन गोपनीयता सेटिंग", es = "🔒 Privacidad de anuncios", fr = "🔒 Confidentialité des pubs", ar = "🔒 إعدادات خصوصية الإعلانات", de = "🔒 Werbe-Datenschutz", pt = "🔒 Privacidade de anúncios", ru = "🔒 Настройки рекламы", ja = "🔒 広告のプライバシー設定", th = "🔒 ตั้งค่าความเป็นส่วนตัวของโฆษณา", vi = "🔒 Cài đặt quyền riêng tư quảng cáo", id = "🔒 Pengaturan privasi iklan", tw = "🔒 廣告隱私設定"), color = Ui.text.copy(alpha = 0.7f), fontSize = 13.sp)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    // 🎨 장착한 캐릭터마다 다른 움직이는 배경
    val popupOn = showRanking || showFriends || showDaily || showStarter || showAi || showSettings || showCharacters || showHeroInfo ||
        showRules || showRanks || showAdmin || showOnline || showMusic || cardOf != null || adventure != null
    CharacterScene(p?.equipped.shownSkin(), Modifier.fillMaxSize(), paused = popupOn)
    // 🧭 로비 안내가 짚을 곳의 자리 (화면 절대 좌표)
    val tourBounds = remember { mutableStateMapOf<TourSpot, androidx.compose.ui.geometry.Rect>() }
    fun Modifier.tourSpot(s: TourSpot) = onGloballyPositioned { tourBounds[s] = it.boundsInRoot() }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // ── 윗줄: 🌐 언어 · 🔊 음악 켜기/끄기 · 🎵 음악 고르기 · ⚙️ 설정
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                LanguageMenu(Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                MusicToggle()
                Spacer(Modifier.width(6.dp))
                Text(
                    "🎵", fontSize = 18.sp,
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
                        .clickable { showMusic = true }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                "⚙️", fontSize = 18.sp,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
                    .clickable { showSettings = true }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        // 관리자만: 🛠 포인트 수정 · 🟢 동시 접속자 수 (윗줄이 좁아지지 않게 아랫줄에)
        if (ui.profile?.admin == true || ui.onlineCount != null) {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (ui.profile?.admin == true) {
                    Text(
                        "🛠", fontSize = 18.sp,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
                            .clickable { showAdmin = true }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                ui.onlineCount?.let { n ->
                    Text(
                        tr("🟢 ${n}명 접속", "🟢 $n online", zh = "🟢 在线 $n", hi = "🟢 $n ऑनलाइन", es = "🟢 $n en línea",
                            fr = "🟢 $n en ligne", ar = "🟢 $n متصل", de = "🟢 $n online", pt = "🟢 $n online",
                            ru = "🟢 $n в сети", ja = "🟢 ${n}人接続中", th = "🟢 ออนไลน์ ${n} คน", vi = "🟢 ${n} đang online", id = "🟢 ${n} online", tw = "🟢 線上 ${n}"),
                        fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFF2E7D32),
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
                            .clickable { showOnline = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Credential Manager가 실패하면 예전 방식 구글 로그인 창으로 다시 시도.
        // 로그인 중(loading)에는 로그인 카드가 화면에서 빠지므로, 항상 있는 이 자리에서 띄움
        val legacyLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
        ) { r -> vm.onLegacySignInResult(r.data) }
        val legacyIntent by vm.legacySignIn.collectAsState()
        LaunchedEffect(legacyIntent) {
            legacyIntent?.let { vm.onLegacySignInLaunched(); legacyLauncher.launch(it) }
        }

        Spacer(Modifier.height(8.dp))
        // ── 내 정보 (로그인 전에는 로그인/접속 상태 카드)
        SoftCard {
            when {
                                !ui.onlineAvailable -> Text(
                                    tr("온라인 대전은 Firebase 설정(google-services.json)을 넣고 다시 빌드하면 열려요.\n지금은 AI 연습을 즐겨 주세요!", "Online play opens once Firebase (google-services.json) is added and the app is rebuilt.\nEnjoy AI practice for now!", th = "โหมดออนไลน์จะเปิดเมื่อเพิ่ม Firebase (google-services.json) และบิลด์แอปใหม่\nตอนนี้ฝึกกับ AI ไปก่อนนะ!", vi = "Chơi online sẽ mở khi thêm Firebase (google-services.json) và build lại app.\nGiờ hãy luyện với AI nhé!", id = "Mode online terbuka setelah Firebase (google-services.json) ditambahkan dan aplikasi dibangun ulang.\nMain latihan AI dulu ya!", hi = "Firebase (google-services.json) जोड़कर ऐप दोबारा बनाने पर ऑनलाइन खेल खुलेगा।\nतब तक AI के साथ अभ्यास का मज़ा लें!", ar = "يُفتح اللعب عبر الإنترنت بعد إضافة Firebase (google-services.json) وإعادة بناء التطبيق.\nاستمتع بالتدريب مع الذكاء الاصطناعي الآن!", zh = "添加 Firebase（google-services.json）并重新构建应用后即可在线对战。\n现在先享受 AI 练习吧！", es = "El juego en línea se abre al añadir Firebase (google-services.json) y recompilar la app.\n¡Por ahora disfruta practicando con la IA!", fr = "Le jeu en ligne s’ouvre une fois Firebase (google-services.json) ajouté et l’app recompilée.\nEn attendant, entraîne-toi contre l’IA !", de = "Online-Spiele gibt es, sobald Firebase (google-services.json) hinzugefügt und die App neu gebaut ist.\nBis dahin viel Spaß beim KI-Training!", pt = "O jogo online abre depois de adicionar o Firebase (google-services.json) e recompilar o app.\nPor enquanto, divirta-se treinando com a IA!", ru = "Онлайн-игра откроется после добавления Firebase (google-services.json) и пересборки приложения.\nПока тренируйтесь с ИИ!", ja = "Firebase（google-services.json）を入れてアプリを再ビルドするとオンライン対戦が開きます。\n今はAI練習を楽しんでください！", tw = "添加 Firebase（google-services.json）並重新建置應用後即可線上對戰。\n現在先享受 AI 練習吧！"),
                                    color = Ui.text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                                )
                                ui.needsLogin && !ui.loading -> Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    // 🎓 로그인 전에 튜토리얼을 끝냈으면 받을 보상 안내
                                    if (vm.guestReward.collectAsState().value) {
                                        Text(GuestText.waiting, color = Color(0xFFC88A00), fontWeight = FontWeight.Black, fontSize = 14.sp, textAlign = TextAlign.Center)
                                        Spacer(Modifier.height(6.dp))
                                    }
                                    Text(tr(
                "구글 계정으로 로그인하면\n점수와 전적이 계정에 저장돼요",
                "Sign in with Google to save\nyour score and record",
                zh = "用 Google 登录，\n保存你的分数和战绩", hi = "Google से साइन इन करें और\nअपना स्कोर व रिकॉर्ड सेव करें", es = "Inicia sesión con Google para guardar\ntu puntuación y récord", fr = "Connecte-toi avec Google pour sauvegarder\nton score et ton palmarès", ar = "سجّل الدخول عبر Google لحفظ\nنقاطك وسجلّك", de = "Melde dich mit Google an, um\nPunkte und Bilanz zu speichern", pt = "Entre com o Google para salvar\nsua pontuação e histórico", ru = "Войдите через Google, чтобы сохранить\nсчёт и статистику", ja = "Google でログインすると\nスコアと戦績が保存されます", th = "เข้าสู่ระบบด้วย Google เพื่อบันทึก\nคะแนนและสถิติ", vi = "Đăng nhập Google để lưu\nđiểm và thành tích", id = "Masuk dengan Google untuk menyimpan\nskor dan rekormu", tw = "用 Google 登入，\n儲存你的分數和戰績",
                ), color = Ui.text, textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(4.dp))
                                    Text(tr(
                "상대에게는 구글 이름 대신 닉네임만 보여요",
                "Opponents only see your nickname, not your Google name",
                zh = "对手只能看到你的昵称，看不到 Google 名字", hi = "विरोधियों को सिर्फ़ आपका निकनेम दिखेगा, Google नाम नहीं", es = "Los rivales solo ven tu apodo, no tu nombre de Google", fr = "Les adversaires ne voient que ton pseudo, pas ton nom Google", ar = "يرى الخصوم لقبك فقط وليس اسمك في Google", de = "Gegner sehen nur deinen Spitznamen, nicht deinen Google-Namen", pt = "Os rivais só veem seu apelido, não seu nome do Google", ru = "Соперники видят только ваш ник, а не имя в Google", ja = "相手にはGoogleの名前ではなくニックネームだけが表示されます", th = "คู่แข่งจะเห็นแค่ชื่อเล่น ไม่เห็นชื่อ Google", vi = "Đối thủ chỉ thấy biệt danh, không thấy tên Google", id = "Lawan hanya melihat nama panggilan, bukan nama Google", tw = "對手只能看到你的暱稱，看不到 Google 名字",
                ), fontSize = 12.sp, color = Ui.text.copy(alpha = 0.6f))
                                    Spacer(Modifier.height(12.dp))
                                    val activity = LocalContext.current
                                    Button(
                                        onClick = { vm.signInWithGoogle(activity) },
                                        shape = RoundedCornerShape(24.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ui.text),
                                        border = BorderStroke(1.dp, Color(0xFFDADCE0)),
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                    ) {
                                        Text("G", fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color(0xFF4285F4))
                                        Spacer(Modifier.width(10.dp))
                                        Text(tr("Google로 시작하기", "Continue with Google", zh = "使用 Google 继续", hi = "Google के साथ जारी रखें", es = "Continuar con Google", fr = "Continuer avec Google", ar = "المتابعة باستخدام Google", de = "Mit Google fortfahren", pt = "Continuar com o Google", ru = "Продолжить с Google", ja = "Google で続ける", th = "ดำเนินการต่อด้วย Google", vi = "Tiếp tục với Google", id = "Lanjut dengan Google", tw = "使用 Google 繼續"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(GuestText.noLogin, fontSize = 12.sp, color = Ui.text.copy(alpha = 0.75f), textAlign = TextAlign.Center)
                                    if (ui.error != null) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(ui.error!!, color = Ui.danger, fontSize = 12.sp, textAlign = TextAlign.Center)
                                    }
                                }
                                ui.loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(22.dp), color = Ui.primary, strokeWidth = 3.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(tr("서버에 접속하는 중…", "Connecting to server…", zh = "正在连接服务器…", hi = "सर्वर से जुड़ रहे हैं…", es = "Conectando con el servidor…", fr = "Connexion au serveur…", ar = "جارٍ الاتصال بالخادم…", de = "Verbinde mit dem Server…", pt = "Conectando ao servidor…", ru = "Подключение к серверу…", ja = "サーバーに接続中…", th = "กำลังเชื่อมต่อเซิร์ฟเวอร์…", vi = "Đang kết nối máy chủ…", id = "Menghubungkan ke server…", tw = "正在連接伺服器…"), color = Ui.text)
                                }
                p != null -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            // 🐰 연승 토끼 장착 중이면 이름 옆에 지금 연승 리본 수
                            // (계급 배지 줄에 넣으면 핑크다이아처럼 긴 배지와 겹쳐 "계급표"가 세로로 깨짐)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ui.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                if (p.equipped == Animal.RABBIT) RibbonBadge(p.winStreak)
                            }
                            // 🌈 땅을 사서 독립했으면 칭호 (누르면 엔딩 다시 보기)
                            if (p.land) IndependentBadge(Modifier.padding(top = 2.dp).clickable(onClick = vm::showLandEnding))
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.tourSpot(TourSpot.RANKS).clickable { showRanks = true },
                            ) {
                                RankBadge(p.score)
                                Spacer(Modifier.width(4.dp))
                                Text(tr("  계급표 ›", "  Ranks ›", zh = "  等级表 ›", hi = "  रैंक ›", es = "  Rangos ›", fr = "  Rangs ›", ar = "  الرتب ›", de = "  Ränge ›", pt = "  Ranks ›", ru = "  Ранги ›", ja = "  ランク表 ›", th = "  ระดับ ›", vi = "  Các hạng ›", id = "  Pangkat ›", tw = "  等級表 ›"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ui.accent, maxLines = 1, softWrap = false)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                tr(
                                    "${p.wins}승 ${p.losses}패 · 💖 ${p.potions} · 💰 ${p.coins}",
                                    "${p.wins}W ${p.losses}L · 💖 ${p.potions} · 💰 ${p.coins}",
                                    zh = "${p.wins}胜 ${p.losses}负 · 💖 ${p.potions} · 💰 ${p.coins}",
                                    hi = "${p.wins}जीत ${p.losses}हार · 💖 ${p.potions} · 💰 ${p.coins}",
                                    es = "${p.wins}V ${p.losses}D · 💖 ${p.potions} · 💰 ${p.coins}",
                                    fr = "${p.wins}V ${p.losses}D · 💖 ${p.potions} · 💰 ${p.coins}",
                                    ar = "${p.wins} فوز ${p.losses} خسارة · 💖 ${p.potions} · 💰 ${p.coins}",
                                    de = "${p.wins}S ${p.losses}N · 💖 ${p.potions} · 💰 ${p.coins}",
                                    pt = "${p.wins}V ${p.losses}D · 💖 ${p.potions} · 💰 ${p.coins}",
                                    ru = "${p.wins}П ${p.losses}Пр · 💖 ${p.potions} · 💰 ${p.coins}",
                                    ja = "${p.wins}勝 ${p.losses}敗 · 💖 ${p.potions} · 💰 ${p.coins}", th = "ชนะ ${p.wins} แพ้ ${p.losses} · 💖 ${p.potions} · 💰 ${p.coins}", vi = "${p.wins}T ${p.losses}B · 💖 ${p.potions} · 💰 ${p.coins}", id = "${p.wins}M ${p.losses}K · 💖 ${p.potions} · 💰 ${p.coins}", tw = "${p.wins}勝 ${p.losses}負 · 💖 ${p.potions} · 💰 ${p.coins}",
                                ),
                                fontSize = 13.sp, color = Ui.text.copy(alpha = 0.7f),
                            )
                            // 🐈‍⬛ 아홉목숨냥을 쓰는 중이면 이번 달 남은 목숨
                            if (p.equipped == Animal.NINE_CAT) Text(
                                NewCatText.nineLobby(com.bubble.game.data.OnlineRepository.livesLeft(p), Shop.NINE_LIVES),
                                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE8673A),
                            )
                            // ⏱ 적용 중인 시계 햄스터 (누르면 캐릭터 창에서 바꾸기)
                            p.clock?.let { c ->
                                Text(
                                    ClockText.lobbyBadge(c.label, p.animalCount(c)),
                                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC77700),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .background(Color(0xFFFFF3C4), RoundedCornerShape(10.dp))
                                        .clickable { showCharacters = true }
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${p.score}", fontWeight = FontWeight.Black, fontSize = 26.sp, color = Ui.primaryDark)
                            Text(tr("점", "pts", zh = "分", hi = "अंक", es = "pts", fr = "pts", ar = "نقطة", de = "Pkt", pt = "pts", ru = "очк.", ja = "点", th = "แต้ม", vi = "điểm", id = "poin", tw = "分"), fontSize = 12.sp, color = Ui.text.copy(alpha = 0.7f))
                        }
                    }
                }
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(ui.error ?: tr("접속하지 못했어요", "Could not connect", zh = "无法连接", hi = "कनेक्ट नहीं हो सका", es = "No se pudo conectar", fr = "Connexion impossible", ar = "تعذّر الاتصال", de = "Verbindung fehlgeschlagen", pt = "Não foi possível conectar", ru = "Не удалось подключиться", ja = "接続できませんでした", th = "เชื่อมต่อไม่ได้", vi = "Không kết nối được", id = "Tidak bisa terhubung", tw = "無法連接"), color = Ui.danger, textAlign = TextAlign.Center)
                    TextButton(onClick = vm::connect) { Text(tr("다시 시도", "Retry", zh = "重试", hi = "फिर कोशिश करें", es = "Reintentar", fr = "Réessayer", ar = "إعادة المحاولة", de = "Erneut versuchen", pt = "Tentar de novo", ru = "Повторить", ja = "再試行", th = "ลองใหม่", vi = "Thử lại", id = "Coba lagi", tw = "重試")) }
                }
            }
            if (ui.error != null && ui.profile != null) {
                Text(ui.error!!, color = Ui.danger, fontSize = 12.sp)
            }
        }

        // ── 가운데: 내 캐릭터를 크게 + 양옆 메뉴
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        // 양옆 버튼이 들어갈 높이가 모자라면 (작은 폰 · 큰 글씨 · 아래 안내 문구) 버튼을 줄여서 글자가 잘리지 않게
        val sideCount = maxOf(if (ui.onlineAvailable) 3 else 2, if (p?.starterPack == false) 3 else 2)
        val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        val perButton = 70f + 14f * fontScale
        val sideScale = (maxHeight.value / (sideCount * perButton + (sideCount - 1) * 6f)).coerceIn(0.6f, 1f)
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp * sideScale), horizontalAlignment = Alignment.CenterHorizontally) {
                if (p != null) {
                    LobbyIconButton("🛒", tr("상점", "Shop", zh = "商店", hi = "दुकान", es = "Tienda", fr = "Boutique", ar = "المتجر", de = "Shop", pt = "Loja", ru = "Магазин", ja = "ショップ", th = "ร้านค้า", vi = "Cửa hàng", id = "Toko", tw = "商店"), bg = Ui.gold, bob = true, scale = sideScale, modifier = Modifier.tourSpot(TourSpot.SHOP), onClick = vm::openShop)
                    LobbyIconButton("🏆", tr("랭킹", "Ranking", zh = "排行榜", hi = "रैंकिंग", es = "Ranking", fr = "Classement", ar = "الترتيب", de = "Rangliste", pt = "Ranking", ru = "Рейтинг", ja = "ランキング", th = "อันดับ", vi = "Xếp hạng", id = "Peringkat", tw = "排行榜"), scale = sideScale, onClick = { showRanking = true })
                    if (ui.onlineAvailable) {
                        val social = ui.social
                        val waiting = (social?.incoming?.size ?: 0) + (social?.pendingGifts?.size ?: 0)
                        val online = social?.friends?.count { it.online } ?: 0
                        LobbyIconButton(
                            "👥", tr("친구", "Friends", zh = "好友", hi = "दोस्त", es = "Amigos", fr = "Amis", ar = "الأصدقاء", de = "Freunde", pt = "Amigos", ru = "Друзья", ja = "友だち", th = "เพื่อน", vi = "Bạn bè", id = "Teman", tw = "好友") + if (online > 0) " 🟢$online" else "",
                            badge = if (waiting > 0) "$waiting" else null,
                            scale = sideScale, modifier = Modifier.tourSpot(TourSpot.FRIENDS), onClick = { showFriends = true; vm.refreshSocial() },
                        )
                    }
                }
            }
            LobbyHero(
                p, modifier = Modifier.weight(1f).fillMaxHeight(), paused = popupOn,
                onClick = { if (p != null) showHeroInfo = true },
                onChange = { if (p != null) showCharacters = true },
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (p != null) {
                    LobbyIconButton(
                        "", tr("출석", "Check-in", zh = "签到", hi = "हाज़िरी", es = "Asistencia", fr = "Présence", ar = "الحضور", de = "Check-in", pt = "Presença", ru = "Отметка", ja = "出席", th = "เช็กอิน", vi = "Điểm danh", id = "Absen", tw = "簽到"),
                        badge = if (p.checkinDay != OnlineRepository.today()) "!" else null,
                        icon = { BlankCalendarIcon() },
                        scale = sideScale, modifier = Modifier.tourSpot(TourSpot.CHECKIN), onClick = { showDaily = true },
                    )
                    // 🗺️ 햄스터 모험: 다 깰 때까지 느낌표
                    if (ui.onlineAvailable) LobbyIconButton(
                        "🗺️", StageText.menu,
                        badge = if (p.stageClear < com.bubble.game.game.Stages.all.size) "!" else null,
                        scale = sideScale, onClick = { vm.openAdventure() },
                    )
                    if (!p.starterPack) LobbyIconButton("🎁", tr("선물", "Gift", zh = "礼包", hi = "उपहार", es = "Regalo", fr = "Cadeau", ar = "هدية", de = "Geschenk", pt = "Presente", ru = "Подарок", ja = "プレゼント", th = "ของขวัญ", vi = "Quà", id = "Hadiah", tw = "禮包"), badge = "!", wiggle = true, scale = sideScale, onClick = { showStarter = true })
                }
            }
        }
        }

        // ── 아래: 🎲 랜덤 매칭 (가장 크게) · 🤖 AI 대전
        ui.info?.let {
            Text(it, color = Ui.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
        // 🔁 AI 대전 뒤에도 사람 상대를 찾는 중이면 랜덤 매칭 버튼 바로 위에 (눈에 잘 띄게)
        ui.bgMatchUntil?.let { until ->
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BackgroundMatchChip(until, onCancel = vm::stopBackgroundMatch, modifier = Modifier.shadow(4.dp, RoundedCornerShape(50)).background(Color.White, RoundedCornerShape(50)))
            }
            Spacer(Modifier.height(10.dp))
        }
                BigButton(
                    text = tr("🎲  랜덤 매칭", "🎲  Random Match", zh = "🎲  随机匹配", hi = "🎲  रैंडम मैच", es = "🎲  Partida aleatoria", fr = "🎲  Match aléatoire", ar = "🎲  مباراة عشوائية", de = "🎲  Zufallsmatch", pt = "🎲  Partida aleatória", ru = "🎲  Случайный матч", ja = "🎲  ランダムマッチ", th = "🎲  จับคู่สุ่ม", vi = "🎲  Ghép trận ngẫu nhiên", id = "🎲  Laga Acak", tw = "🎲  隨機配對"),
                    sub = tr(
        "익명의 상대와 1:1 대결 · 승리 +${OnlineRepository.WIN_POINTS} · 패배 -${OnlineRepository.LOSE_POINTS}",
        "1:1 vs an anonymous player · Win +${OnlineRepository.WIN_POINTS} · Lose -${OnlineRepository.LOSE_POINTS}",
        zh = "与匿名玩家 1:1 对战 · 胜 +${OnlineRepository.WIN_POINTS} · 负 -${OnlineRepository.LOSE_POINTS}", hi = "गुमनाम खिलाड़ी से 1:1 · जीत +${OnlineRepository.WIN_POINTS} · हार -${OnlineRepository.LOSE_POINTS}", es = "1:1 contra un jugador anónimo · Gana +${OnlineRepository.WIN_POINTS} · Pierde -${OnlineRepository.LOSE_POINTS}", fr = "1:1 contre un joueur anonyme · Victoire +${OnlineRepository.WIN_POINTS} · Défaite -${OnlineRepository.LOSE_POINTS}", ar = "1:1 ضد لاعب مجهول · الفوز +${OnlineRepository.WIN_POINTS} · الخسارة -${OnlineRepository.LOSE_POINTS}", de = "1:1 gegen anonyme Gegner · Sieg +${OnlineRepository.WIN_POINTS} · Niederlage -${OnlineRepository.LOSE_POINTS}", pt = "1:1 contra um jogador anônimo · Vitória +${OnlineRepository.WIN_POINTS} · Derrota -${OnlineRepository.LOSE_POINTS}", ru = "1:1 с анонимным игроком · Победа +${OnlineRepository.WIN_POINTS} · Поражение -${OnlineRepository.LOSE_POINTS}", ja = "匿名の相手と1対1 · 勝ち +${OnlineRepository.WIN_POINTS} · 負け -${OnlineRepository.LOSE_POINTS}", th = "1:1 กับผู้เล่นนิรนาม · ชนะ +${OnlineRepository.WIN_POINTS} · แพ้ -${OnlineRepository.LOSE_POINTS}", vi = "1:1 với người lạ · Thắng +${OnlineRepository.WIN_POINTS} · Thua -${OnlineRepository.LOSE_POINTS}", id = "1:1 lawan pemain anonim · Menang +${OnlineRepository.WIN_POINTS} · Kalah -${OnlineRepository.LOSE_POINTS}", tw = "與匿名玩家 1:1 對戰 · 勝 +${OnlineRepository.WIN_POINTS} · 負 -${OnlineRepository.LOSE_POINTS}",
        ) + "\n" + tr(
        "10초 안에 상대가 없으면 🤖 AI와 대결 · 이 판은 져도 감점 없어요",
        "No opponent in 10s? Face 🤖 AI · No points lost if you lose",
        zh = "10 秒内没有对手将与 🤖 AI 对战 · 输了也不扣分", hi = "10 सेकंड में विरोधी नहीं तो 🤖 AI · हारने पर अंक नहीं कटेंगे", es = "¿Sin rival en 10 s? Juegas contra 🤖 IA · Si pierdes, no pierdes puntos", fr = "Pas d’adversaire en 10 s ? 🤖 IA · Aucune perte de points", ar = "لا خصم خلال 10 ث؟ ستواجه 🤖 الذكاء الاصطناعي · بلا خسارة نقاط", de = "Kein Gegner in 10 s? 🤖 KI · Kein Punktverlust bei Niederlage", pt = "Sem rival em 10 s? Enfrente 🤖 IA · Sem perder pontos", ru = "Нет соперника за 10 с? 🤖 ИИ · Очки не снимут", ja = "10秒以内に相手がいなければ 🤖 AIと対戦 · 負けても減点なし", th = "ไม่มีคู่แข่งใน 10 วิ? เจอ 🤖 AI · แพ้ก็ไม่เสียแต้ม", vi = "Không có đối thủ trong 10s? Đấu 🤖 AI · Thua không bị trừ điểm", id = "Tak ada lawan dalam 10 dtk? Lawan 🤖 AI · Kalah tak kurangi poin", tw = "10 秒內沒有對手將與 🤖 AI 對戰 · 輸了也不扣分",
        ),
                    enabled = canPlayOnline,
                    modifier = Modifier.tourSpot(TourSpot.MATCH),
                    onClick = vm::startMatching,
                )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { showAi = true },
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(tr("🤖  AI 대전", "🤖  AI Battle", zh = "🤖  AI 对战", hi = "🤖  AI मुकाबला", es = "🤖  Batalla contra IA", fr = "🤖  Combat contre l’IA", ar = "🤖  معركة ضد الذكاء الاصطناعي", de = "🤖  KI-Duell", pt = "🤖  Batalha contra IA", ru = "🤖  Бой с ИИ", ja = "🤖  AI対戦", th = "🤖  แข่งกับ AI", vi = "🤖  Đấu với AI", id = "🤖  Laga AI", tw = "🤖  AI 對戰"), fontSize = 18.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Text(AiLevel.entries.joinToString(" · ") { it.label }, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
    }
    val calm = ui.isCalm() && !prologueOn && !popupOn && !renaming && !confirmDelete && canPlayOnline
    // 🧭 새로 온 사람에게 처음 한 번: 메뉴를 하나씩 짚어 주는 로비 안내
    val tourOn = calm && ui.isNewcomer() && vm.lobbyTour.collectAsState().value
    if (tourOn) LobbyTour(tourBounds, onDone = vm::finishLobbyTour)
    // 📅 오늘 출석을 안 했으면 하루 한 번 출석 팝업 (로비 안내가 끝난 뒤, 사람 상대를 찾는 중이 아닐 때)
    val askCheckin = calm && !tourOn && ui.bgMatchUntil == null && vm.checkinPopupDue()
    LaunchedEffect(askCheckin) {
        if (askCheckin) {
            delay(700)
            vm.checkinPopupShown()
            showDaily = true
        }
    }
    }

    // 처음 실행이면 📜 프롤로그를 먼저 보고 환영 팝업
    val prologueShowing by vm.prologue.collectAsState()
    if (!prologueShowing) ui.welcome?.let { (kind, score) -> WelcomeDialog(kind, score, onDismiss = vm::dismissWelcome) }
    ui.profile?.weeklyReward?.takeIf { !it.seen }?.let { w ->
        LaunchedEffect(w.week) { com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.WEEKLY) }
        AlertDialog(
            onDismissRequest = vm::ackWeeklyReward,
            title = { Text(tr("🏆 주간 랭킹 보상!", "🏆 Weekly ranking reward!", zh = "🏆 每周排行奖励！", hi = "🏆 साप्ताहिक रैंकिंग इनाम!", es = "🏆 ¡Premio semanal!", fr = "🏆 Récompense hebdo !", ar = "🏆 مكافأة الترتيب الأسبوعية!", de = "🏆 Wochenbelohnung!", pt = "🏆 Prêmio semanal!", ru = "🏆 Недельная награда!", ja = "🏆 週間ランキング報酬！", th = "🏆 รางวัลอันดับประจำสัปดาห์!", vi = "🏆 Thưởng xếp hạng tuần!", id = "🏆 Hadiah peringkat mingguan!", tw = "🏆 每週排行獎勵！"), fontWeight = FontWeight.Black) },
            text = {
                Text(
                    if (w.play) tr("지난주 주간 랭킹 참여 보상! 💰 상점 포인트 ${w.coins}점을 드렸어요 🎉", "Thanks for playing in last week's ranking! Here are 💰 ${w.coins} shop points 🎉",
                        zh = "上周排行参与奖励！获得 💰 ${w.coins} 商店积分 🎉", hi = "पिछले हफ़्ते की रैंकिंग में खेलने का इनाम! 💰 ${w.coins} शॉप पॉइंट 🎉",
                        es = "¡Premio por participar la semana pasada! Toma 💰 ${w.coins} puntos 🎉", fr = "Merci d'avoir joué la semaine dernière ! 💰 ${w.coins} points 🎉",
                        ar = "مكافأة المشاركة في ترتيب الأسبوع الماضي! 💰 ${w.coins} نقطة 🎉", de = "Teilnahmebelohnung für letzte Woche! 💰 ${w.coins} Shop-Punkte 🎉",
                        pt = "Prêmio por participar na semana passada! 💰 ${w.coins} pontos 🎉", ru = "Награда за участие на прошлой неделе! 💰 ${w.coins} очков 🎉",
                        ja = "先週のランキング参加報酬！💰 ショップポイント ${w.coins} をプレゼント 🎉", th = "รางวัลเข้าร่วมอันดับสัปดาห์ที่แล้ว! รับ 💰 ${w.coins} แต้มร้านค้า 🎉", vi = "Thưởng tham gia xếp hạng tuần trước! Nhận 💰 ${w.coins} điểm cửa hàng 🎉", id = "Hadiah ikut peringkat minggu lalu! Ini 💰 ${w.coins} poin toko 🎉", tw = "上週排行參與獎勵！獲得 💰 ${w.coins} 商店積分 🎉")
                    else tr("지난주 ${w.rank}위! 💰 상점 포인트 ${w.coins}점을 드렸어요 🎉", "You were #${w.rank} last week! Here are 💰 ${w.coins} shop points 🎉",
                        zh = "上周第 ${w.rank} 名！获得 💰 ${w.coins} 商店积分 🎉", hi = "पिछले हफ़्ते #${w.rank}! 💰 ${w.coins} शॉप पॉइंट 🎉",
                        es = "¡Quedaste #${w.rank} la semana pasada! Toma 💰 ${w.coins} puntos 🎉", fr = "Tu étais #${w.rank} la semaine dernière ! 💰 ${w.coins} points 🎉",
                        ar = "كنت #${w.rank} الأسبوع الماضي! 💰 ${w.coins} نقطة 🎉", de = "Letzte Woche Platz ${w.rank}! 💰 ${w.coins} Shop-Punkte 🎉",
                        pt = "Você foi #${w.rank} na semana passada! 💰 ${w.coins} pontos 🎉", ru = "На прошлой неделе #${w.rank}! 💰 ${w.coins} очков 🎉",
                        ja = "先週は${w.rank}位！💰 ショップポイント ${w.coins} をプレゼント 🎉", th = "สัปดาห์ที่แล้วคุณได้อันดับ #${w.rank}! รับ 💰 ${w.coins} แต้มร้านค้าไปเลย 🎉", vi = "Tuần trước bạn hạng #${w.rank}! Nhận 💰 ${w.coins} điểm cửa hàng 🎉", id = "Minggu lalu kamu #${w.rank}! Ini 💰 ${w.coins} poin toko 🎉", tw = "上週第 ${w.rank} 名！獲得 💰 ${w.coins} 商店積分 🎉"),
                    fontSize = 16.sp,
                )
            },
            confirmButton = { TextButton(onClick = vm::ackWeeklyReward) { Text(tr("받았어요!", "Got it!", zh = "收到！", hi = "मिल गया!", es = "¡Genial!", fr = "Super !", ar = "تم!", de = "Danke!", pt = "Valeu!", ru = "Ура!", ja = "受け取った！", th = "รับแล้ว!", vi = "Đã nhận!", id = "Siap!", tw = "收到！"), fontWeight = FontWeight.Black) } },
        )
    }
    if (showRules) RulesDialog(onTutorial = { showRules = false; vm.startTutorial() }) { showRules = false }
    // 🎓 처음 한 번: 튜토리얼 권하기 (가입 환영 팝업이 닫힌 뒤)
    val prof = ui.profile
    if (prof != null && !prof.tutorialDone && !prof.tutorialSeen && !ui.guestTutorialUsed && ui.welcome == null && !tutorialAsked && !prologueShowing && !ui.landEnding) {
        TutorialPrompt(
            onStart = { tutorialAsked = true; vm.startTutorial() },
            onLater = { tutorialAsked = true; vm.finishTutorial(false) },
        )
    }
    if (showRanks) RanksDialog(ui.profile?.score ?: 0) { showRanks = false }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(tr("정말 계정을 삭제할까요?", "Delete your account?", zh = "确定要删除账号吗？", hi = "क्या खाता हटाना है?", es = "¿Eliminar tu cuenta?", fr = "Supprimer ton compte ?", ar = "هل تريد حذف حسابك؟", de = "Konto wirklich löschen?", pt = "Excluir sua conta?", ru = "Удалить аккаунт?", ja = "アカウントを削除しますか？", th = "ลบบัญชีจริงไหม?", vi = "Xóa tài khoản thật sao?", id = "Hapus akunmu?", tw = "確定要刪除帳號嗎？"), fontWeight = FontWeight.Black) },
            text = {
                Text(
                    tr(
                        "점수, 계급, 승패 기록, 부활물약, 동물 친구가 모두 사라지고 되돌릴 수 없어요.\n" +
                            "진행 중인 대전은 기권 처리돼요.\n\n같은 구글 계정으로 다시 로그인하면 1000점부터 새로 시작해요.",
                        "Your score, rank, record, potions and animal friends will be gone for good.\n" +
                            "Any game in progress counts as a forfeit.\n\nSigning in again with the same Google account starts fresh at 1000 pts.",
                        zh = "分数、等级、战绩、药水和动物伙伴都会永久消失。\n进行中的对战将判为弃权。\n\n用同一个 Google 账号重新登录会从 1000 分重新开始。",
                        hi = "आपका स्कोर, रैंक, रिकॉर्ड, पोशन और जानवर दोस्त हमेशा के लिए चले जाएँगे।\nचल रहा गेम हार माना जाएगा।\n\nउसी Google खाते से फिर साइन इन करने पर 1000 अंक से नई शुरुआत होगी।",
                        es = "Tu puntuación, rango, récord, pociones y amigos animales desaparecerán para siempre.\nLa partida en curso contará como abandono.\n\nSi vuelves a entrar con la misma cuenta de Google, empezarás de nuevo con 1000 pts.",
                        fr = "Ton score, ton rang, ton palmarès, tes potions et tes amis animaux disparaîtront pour toujours.\nUne partie en cours compte comme un abandon.\n\nEn te reconnectant avec le même compte Google, tu repars à 1000 pts.",
                        ar = "ستختفي نقاطك ورتبتك وسجلّك وجرعاتك وأصدقاؤك الحيوانات نهائيًا.\nأي مباراة جارية تُحتسب انسحابًا.\n\nإذا سجّلت الدخول مجددًا بنفس حساب Google ستبدأ من جديد بـ 1000 نقطة.",
                        de = "Punkte, Rang, Bilanz, Tränke und Tierfreunde sind dann für immer weg.\nEine laufende Partie zählt als Aufgabe.\n\nMeldest du dich mit demselben Google-Konto wieder an, startest du neu mit 1000 Pkt.",
                        pt = "Sua pontuação, rank, histórico, poções e amigos animais vão sumir para sempre.\nUma partida em andamento conta como desistência.\n\nSe entrar de novo com a mesma conta Google, você recomeça com 1000 pts.",
                        ru = "Счёт, ранг, статистика, зелья и друзья-зверята исчезнут навсегда.\nТекущая партия засчитается как поражение.\n\nПри новом входе с тем же аккаунтом Google вы начнёте заново с 1000 очк.",
                        ja = "スコア・ランク・戦績・復活薬・どうぶつの仲間がすべて消え、元に戻せません。\n対戦中のゲームは棄権になります。\n\n同じGoogleアカウントで再ログインすると1000点からやり直しです。", th = "คะแนน ระดับ สถิติ ยา และเพื่อนสัตว์ของคุณจะหายไปถาวร\nเกมที่กำลังเล่นจะนับเป็นการยอมแพ้\n\nถ้าเข้าสู่ระบบด้วยบัญชี Google เดิมอีกครั้ง จะเริ่มใหม่ที่ 1000 แต้ม", vi = "Điểm, hạng, thành tích, thuốc và bạn thú của bạn sẽ mất vĩnh viễn.\nTrận đang chơi sẽ tính là bỏ cuộc.\n\nĐăng nhập lại bằng cùng tài khoản Google sẽ bắt đầu lại từ 1000 điểm.", id = "Skor, pangkat, rekor, ramuan, dan teman hewanmu akan hilang selamanya.\nLaga yang sedang berjalan dihitung menyerah.\n\nMasuk lagi dengan akun Google yang sama akan mulai dari 1000 poin.", tw = "分數、等級、戰績、藥水和動物夥伴都會永久消失。\n進行中的對戰將判為棄權。\n\n用同一個 Google 帳號重新登入會從 1000 分重新開始。",
                    ),
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.deleteAccount() }) {
                    Text(tr("삭제", "Delete", zh = "删除", hi = "हटाएँ", es = "Eliminar", fr = "Supprimer", ar = "حذف", de = "Löschen", pt = "Excluir", ru = "Удалить", ja = "削除", th = "ลบ", vi = "Xóa", id = "Hapus", tw = "刪除"), color = Ui.danger, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(tr("취소", "Cancel", zh = "取消", hi = "रद्द करें", es = "Cancelar", fr = "Annuler", ar = "إلغاء", de = "Abbrechen", pt = "Cancelar", ru = "Отмена", ja = "キャンセル", th = "ยกเลิก", vi = "Hủy", id = "Batal", tw = "取消")) } },
        )
    }
    if (showAdmin) AdminDialog(vm, onClose = { showAdmin = false })
    if (showOnline) AdminOnlineDialog(vm, onClose = { showOnline = false })
    if (renaming) {
        var name by remember { mutableStateOf(ui.profile?.name ?: "") }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text(tr("닉네임", "Nickname", zh = "昵称", hi = "निकनेम", es = "Apodo", fr = "Pseudo", ar = "اللقب", de = "Spitzname", pt = "Apelido", ru = "Ник", ja = "ニックネーム", th = "ชื่อเล่น", vi = "Biệt danh", id = "Nama panggilan", tw = "暱稱")) },
            text = {
                Column {
                    OutlinedTextField(name, { name = it.take(12) }, singleLine = true, label = { Text(tr("최대 12자", "Up to 12 characters", zh = "最多 12 个字符", hi = "अधिकतम 12 अक्षर", es = "Hasta 12 caracteres", fr = "12 caractères max.", ar = "حتى 12 حرفًا", de = "Bis zu 12 Zeichen", pt = "Até 12 caracteres", ru = "До 12 символов", ja = "12文字まで", th = "ไม่เกิน 12 ตัวอักษร", vi = "Tối đa 12 ký tự", id = "Maksimal 12 karakter", tw = "最多 12 個字符")) })
                    Spacer(Modifier.height(8.dp))
                    // 첫 변경은 무료, 그다음은 ✏️ 변경권
                    val p0 = ui.profile
                    Text(
                        when {
                            p0 == null || !p0.freeRenameUsed -> tr("🎁 첫 변경은 무료예요!", "🎁 Your first change is free!", zh = "🎁 第一次修改免费！", es = "🎁 ¡El primer cambio es gratis!",
                                fr = "🎁 Le premier changement est gratuit !", de = "🎁 Die erste Änderung ist gratis!", pt = "🎁 A primeira troca é grátis!", ru = "🎁 Первая смена бесплатно!", ja = "🎁 最初の変更は無料！", th = "🎁 เปลี่ยนครั้งแรกฟรี!", vi = "🎁 Lần đổi đầu tiên miễn phí!", id = "🎁 Ganti pertama gratis!", hi = "🎁 पहली बार बदलना मुफ़्त है!", ar = "🎁 التغيير الأول مجاني!", tw = "🎁 第一次修改免費！")
                            p0.renameTickets > 0 -> tr("✏️ 변경권 1장을 써요 (보유 ${p0.renameTickets}장)", "✏️ Uses 1 rename ticket (you have ${p0.renameTickets})",
                                zh = "✏️ 使用 1 张改名券（拥有 ${p0.renameTickets} 张）", es = "✏️ Usa 1 cupón de cambio (tienes ${p0.renameTickets})", fr = "✏️ Utilise 1 ticket (tu en as ${p0.renameTickets})",
                                de = "✏️ Nutzt 1 Namensticket (du hast ${p0.renameTickets})", pt = "✏️ Usa 1 cupom de troca (você tem ${p0.renameTickets})", ru = "✏️ Тратится 1 талон (у вас ${p0.renameTickets})", ja = "✏️ 変更券を1枚使います（所持${p0.renameTickets}枚）", th = "✏️ ใช้ตั๋วเปลี่ยนชื่อ 1 ใบ (มี ${p0.renameTickets} ใบ)", vi = "✏️ Dùng 1 vé đổi tên (bạn có ${p0.renameTickets})", id = "✏️ Pakai 1 tiket ganti nama (punya ${p0.renameTickets})", hi = "✏️ 1 निकनेम टिकट लगेगा (आपके पास ${p0.renameTickets})", ar = "✏️ يستهلك تذكرة تغيير اسم واحدة (لديك ${p0.renameTickets})", tw = "✏️ 使用 1 張改名券（擁有 ${p0.renameTickets} 張）")
                            else -> tr("✏️ 닉네임 변경권이 필요해요 · 상점에서 ${Shop.RENAME_PRICE}점", "✏️ You need a rename ticket · ${Shop.RENAME_PRICE} pts in the shop",
                                zh = "✏️ 需要改名券 · 商店 ${Shop.RENAME_PRICE} 分", es = "✏️ Necesitas un cupón de cambio · ${Shop.RENAME_PRICE} pts en la tienda",
                                fr = "✏️ Il faut un ticket de pseudo · ${Shop.RENAME_PRICE} pts en boutique", de = "✏️ Du brauchst ein Namensticket · ${Shop.RENAME_PRICE} Pkt im Shop",
                                pt = "✏️ Precisa de um cupom de troca · ${Shop.RENAME_PRICE} pts na loja", ru = "✏️ Нужен талон смены ника · ${Shop.RENAME_PRICE} очк. в магазине",
                                ja = "✏️ ニックネーム変更券が必要です · ショップで${Shop.RENAME_PRICE}点", th = "✏️ ต้องใช้ตั๋วเปลี่ยนชื่อ · ${Shop.RENAME_PRICE} แต้มในร้านค้า", vi = "✏️ Cần vé đổi tên · ${Shop.RENAME_PRICE} điểm trong cửa hàng", id = "✏️ Perlu tiket ganti nama · ${Shop.RENAME_PRICE} poin di toko", hi = "✏️ निकनेम टिकट चाहिए · दुकान में ${Shop.RENAME_PRICE} अंक", ar = "✏️ تحتاج تذكرة تغيير اسم · ${Shop.RENAME_PRICE} نقطة في المتجر", tw = "✏️ 需要改名券 · 商店 ${Shop.RENAME_PRICE} 分")
                        },
                        fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        color = if (p0 != null && p0.freeRenameUsed && p0.renameTickets == 0) Ui.danger else Ui.accent,
                    )
                }
            },
            confirmButton = {
                val p0 = ui.profile
                val canRename = p0 == null || !p0.freeRenameUsed || p0.renameTickets > 0
                if (canRename) {
                    TextButton(onClick = { vm.rename(name); renaming = false }) { Text(tr("저장", "Save", zh = "保存", hi = "सेव करें", es = "Guardar", fr = "Enregistrer", ar = "حفظ", de = "Speichern", pt = "Salvar", ru = "Сохранить", ja = "保存", th = "บันทึก", vi = "Lưu", id = "Simpan", tw = "儲存")) }
                } else {
                    TextButton(onClick = { renaming = false; vm.openShop() }) { Text(tr("🛒 상점 가기", "🛒 Go to shop", zh = "🛒 去商店", es = "🛒 Ir a la tienda", fr = "🛒 Aller à la boutique", de = "🛒 Zum Shop", pt = "🛒 Ir à loja", ru = "🛒 В магазин", ja = "🛒 ショップへ", th = "🛒 ไปร้านค้า", vi = "🛒 Tới cửa hàng", id = "🛒 Ke toko", hi = "🛒 दुकान पर जाएँ", ar = "🛒 اذهب إلى المتجر", tw = "🛒 去商店"), fontWeight = FontWeight.Bold) }
                }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text(tr("취소", "Cancel", zh = "取消", hi = "रद्द करें", es = "Cancelar", fr = "Annuler", ar = "إلغاء", de = "Abbrechen", pt = "Cancelar", ru = "Отмена", ja = "キャンセル", th = "ยกเลิก", vi = "Hủy", id = "Batal", tw = "取消")) } },
        )
    }
}

/**
 * 🐹 로비 한가운데: 내가 장착한 캐릭터를 크게 (둥실둥실). 캐릭터를 누르면 설명 팝업, 🔄 버튼은 바로 바꾸기.
 * 로그인 전에는 기본 햄스터.
 */
@Composable
private fun LobbyHero(p: com.bubble.game.data.Profile?, modifier: Modifier = Modifier, paused: Boolean = false, onClick: () -> Unit, onChange: () -> Unit) {
    // 팝업이 떠 있으면 [paused]: 둥실둥실·빛도 멈춤 (뒤 배경 [CharacterScene]과 같이)
    val bob: Float
    val glow: Float
    if (paused) {
        bob = 0f
        glow = 0.7f
    } else {
        val t = rememberInfiniteTransition(label = "hero")
        bob = t.animateFloat(-6f, 6f, infiniteRepeatable(tween(1_400), RepeatMode.Reverse), label = "bob").value
        glow = t.animateFloat(0.55f, 0.85f, infiniteRepeatable(tween(1_800), RepeatMode.Reverse), label = "glow").value
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // 옆 버튼이 없는 화면(오프라인 등)에서도 너무 커지지 않게 최대 크기를 둠
        val size = minOf(maxWidth, maxHeight, 250.dp) * 0.92f
        // 뒤에 은은한 빛
        Box(
            Modifier
                .size(size)
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = glow), Color.White.copy(alpha = 0f))), CircleShape),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(size * 0.66f)
                    .offset(y = bob.dp)
                    .testTag("lobbyHero")
                    // 동그랗게 자르면 귀·꼬리가 잘려서 물결 효과 없이 누르기만
                    .clickable(
                        enabled = p != null,
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Critter(
                    Side.HAMSTER, Modifier.fillMaxSize(),
                    skin = p?.equipped.shownSkin(), happy = true,
                    ribbons = if (p?.equipped == Animal.RABBIT) p.winStreak.coerceIn(0, Shop.RABBIT_MAX_RIBBONS) else 0,
                )
            }
            if (p != null) {
                Text(
                    tr("🔄 캐릭터 바꾸기", "🔄 Change character", zh = "🔄 更换角色", hi = "🔄 किरदार बदलें", es = "🔄 Cambiar personaje", fr = "🔄 Changer de perso", ar = "🔄 تغيير الشخصية", de = "🔄 Figur wechseln", pt = "🔄 Trocar personagem", ru = "🔄 Сменить персонажа", ja = "🔄 キャラを変える", th = "🔄 เปลี่ยนตัวละคร", vi = "🔄 Đổi nhân vật", id = "🔄 Ganti karakter", tw = "🔄 更換角色"),
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ui.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.8f))
                        .clickable(onClick = onChange)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** 로비 양옆의 동그란 메뉴 버튼: 이모지 + 짧은 이름 (+ 빨간 숫자/느낌표) */
@Composable
private fun LobbyIconButton(
    emoji: String,
    label: String,
    badge: String? = null,
    bg: Color = Color.White,
    bob: Boolean = false,
    wiggle: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    /** 자리가 모자랄 때 동그라미·글자를 이 비율로 줄임 (1 = 원래 크기) */
    scale: Float = 1f,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val t = rememberInfiniteTransition(label = "lobbyIcon")
    val y by t.animateFloat(-3f, 3f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "y")
    val r by t.animateFloat(-8f, 8f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "r")
    Column(
        modifier
            .width(72.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.offset(y = if (bob) y.dp else 0.dp)) {
            Box(
                Modifier
                    .size(56.dp * scale)
                    .shadow(3.dp, CircleShape)
                    .background(bg.copy(alpha = 0.95f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) { icon() }
                else Text(emoji, fontSize = 27.sp * scale, modifier = Modifier.graphicsLayer { rotationZ = if (wiggle) r else 0f })
            }
            badge?.let {
                Text(
                    it, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.TopEnd).background(Ui.danger, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            label, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Ui.text,
            textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp,
            modifier = Modifier.background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(horizontal = 4.dp),
        )
    }
}

/** 로비 메뉴(랭킹·출석·AI 대전·설정…)를 누르면 뜨는 팝업 틀: 제목 + ✕ + 스크롤 내용 */
@Composable
private fun LobbyPopup(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onDismiss)
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF6FB)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 680.dp),
        ) {
            Column(Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Ui.text, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("✕", fontSize = 18.sp, color = Ui.text) }
                }
                content()
            }
        }
    }
}

/** [LobbyPopup]과 같은 모양인데 내용이 긴 목록(랭킹 100줄)일 때: 화면에 보이는 줄만 그림 */
@Composable
private fun LobbyLazyPopup(title: String, onDismiss: () -> Unit, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    BackHandler(onBack = onDismiss)
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF6FB)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 680.dp),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Ui.text, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("✕", fontSize = 18.sp, color = Ui.text) }
                }
                androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f, fill = false), content = content)
            }
        }
    }
}

/** 랭킹 탭: 📅 주간 · 🏆 누적 */
@Composable
private fun RankTabs(weekly: Boolean, onSelect: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Ui.primary.copy(alpha = 0.10f), RoundedCornerShape(50)).padding(3.dp),
    ) {
        listOf(
            true to tr("📅 주간 랭킹", "📅 Weekly", zh = "📅 每周排行", hi = "📅 साप्ताहिक", es = "📅 Semanal", fr = "📅 Hebdo", ar = "📅 أسبوعي", de = "📅 Woche", pt = "📅 Semanal", ru = "📅 Неделя", ja = "📅 週間", th = "📅 รายสัปดาห์", vi = "📅 Tuần", id = "📅 Mingguan", tw = "📅 每週排行"),
            false to tr("🏆 누적 랭킹", "🏆 All-time", zh = "🏆 累计排行", hi = "🏆 कुल", es = "🏆 Total", fr = "🏆 Total", ar = "🏆 الإجمالي", de = "🏆 Gesamt", pt = "🏆 Geral", ru = "🏆 Всё время", ja = "🏆 累計", th = "🏆 ตลอดกาล", vi = "🏆 Mọi thời đại", id = "🏆 Sepanjang masa", tw = "🏆 累計排行"),
        ).forEach { (w, label) ->
            val on = w == weekly
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (on) Ui.primary else Color.Transparent, RoundedCornerShape(50))
                    .clickable { onSelect(w) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) Color.White else Ui.text, fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1)
            }
        }
    }
}

/**
 * 🔔 주간 랭킹 마감 알림 켜기/끄기. 안드로이드 13+는 알림 권한이 필요해서,
 * 처음 한 번은 주간 탭을 볼 때 자동으로 물어보고([autoAsk]: 튜토리얼·환영 팝업이 끝난 뒤), 그다음은 이 줄을 눌러서.
 * 권한을 두 번 거절해 창이 더 안 뜨면 폰 설정의 알림 화면을 엶.
 */
@Composable
private fun PushToggle(on: Boolean, vm: AppViewModel, autoAsk: Boolean) {
    val ctx = LocalContext.current
    var manual by remember { mutableStateOf(false) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) vm.setPush(true)
        else if (manual) runCatching {
            ctx.startActivity(
                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName),
            )
        }
        manual = false
    }
    fun ask() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && !com.bubble.game.push.Push.hasPermission(ctx)) {
            launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else vm.setPush(true)
    }
    LaunchedEffect(autoAsk) {
        if (autoAsk && !com.bubble.game.push.Push.asked(ctx)) {
            com.bubble.game.push.Push.markAsked(ctx)
            if (com.bubble.game.push.Push.enabled(ctx) && !com.bubble.game.push.Push.hasPermission(ctx)) ask()
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Ui.primary.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable { if (on) vm.setPush(false) else { manual = true; ask() } }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (on) "🔔" else "🔕", fontSize = 18.sp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            tr("일요일 저녁 마감 전 알림", "Sunday reminder before it ends", zh = "周日截止前提醒", hi = "रविवार को खत्म होने से पहले याद", es = "Aviso el domingo antes del cierre", fr = "Rappel dimanche avant la fin", ar = "تذكير يوم الأحد قبل الانتهاء", de = "Sonntags-Erinnerung vor Ende", pt = "Lembrete no domingo antes do fim", ru = "Напоминание в воскресенье", ja = "日曜夜の締め切り前のお知らせ", th = "เตือนวันอาทิตย์ก่อนปิด", vi = "Nhắc vào Chủ nhật trước khi kết thúc", id = "Pengingat Minggu sebelum berakhir", tw = "週日截止前提醒"),
            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.text, modifier = Modifier.weight(1f),
        )
        Text(
            if (on) tr("켜짐", "On", zh = "开", hi = "चालू", es = "Sí", fr = "Oui", ar = "تشغيل", de = "An", pt = "Lig.", ru = "Вкл", ja = "オン", th = "เปิด", vi = "Bật", id = "Aktif", tw = "開")
            else tr("꺼짐", "Off", zh = "关", hi = "बंद", es = "No", fr = "Non", ar = "إيقاف", de = "Aus", pt = "Desl.", ru = "Выкл", ja = "オフ", th = "ปิด", vi = "Tắt", id = "Mati", tw = "關"),
            fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White,
            modifier = Modifier
                .background(if (on) Ui.primary else Ui.text.copy(alpha = 0.35f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 3.dp),
        )
    }
}

/** 🏆 지난주 TOP 3: 2위 · 1위 · 3위 단상 (이름 · 그 주 점수 · 받은 💰) */
@Composable
private fun LastWeekPodium(top: List<com.bubble.game.data.RankRow>, myUid: String, onCard: (RankedPlayer) -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF8E1), Color(0xFFFFEEF6))), RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            tr("🏆 지난주 TOP 3", "🏆 Last week's TOP 3", zh = "🏆 上周 TOP 3", hi = "🏆 पिछले हफ़्ते के TOP 3", es = "🏆 TOP 3 de la semana pasada", fr = "🏆 TOP 3 de la semaine dernière", ar = "🏆 أفضل 3 الأسبوع الماضي", de = "🏆 TOP 3 der letzten Woche", pt = "🏆 TOP 3 da semana passada", ru = "🏆 ТОП-3 прошлой недели", ja = "🏆 先週のTOP3", th = "🏆 TOP 3 สัปดาห์ที่แล้ว", vi = "🏆 TOP 3 tuần trước", id = "🏆 TOP 3 minggu lalu", tw = "🏆 上週 TOP 3"),
            fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF8A5A00),
        )
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            // 가운데가 1위 (2위 · 1위 · 3위)
            listOf(1, 0, 2).forEach { i ->
                val r = top.getOrNull(i)
                // 누르면 프로필 카드 (지난주 점수·승패로 표시)
                Column(
                    Modifier.weight(1f).then(if (r != null) Modifier.clip(RoundedCornerShape(12.dp)).clickable { onCard(r.ranked().copy(lastWeek = true)) } else Modifier),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (r != null) {
                        Text(listOf("🥇", "🥈", "🥉")[i], fontSize = if (i == 0) 30.sp else 24.sp)
                        Text(
                            (if (r.uid == myUid) tr("(나) ", "(me) ", zh = "(我) ", ja = "(自分) ", th = "(ฉัน) ", vi = "(tôi) ", id = "(aku) ", hi = "(मैं) ", ar = "(أنا) ", es = "(yo) ", fr = "(moi) ", de = "(ich) ", pt = "(eu) ", ru = "(я) ", tw = "(我) ") else "") + (if (r.land) "🌈 " else "") + Blocked.shown(r.uid, r.name),
                            fontWeight = FontWeight.Black, fontSize = if (i == 0) 14.sp else 13.sp, color = Ui.text,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        )
                        Text(weekPtsText(r.weekPts ?: 0), fontSize = 12.sp, color = Ui.accent, fontWeight = FontWeight.Bold)
                        Text("💰${listOf(1000, 700, 500)[i]}", fontSize = 11.sp, color = Ui.text.copy(alpha = 0.6f))
                        // 단상
                        Box(
                            Modifier.padding(top = 4.dp).fillMaxWidth(0.8f).height(if (i == 0) 22.dp else if (i == 1) 14.dp else 8.dp)
                                .background(listOf(Color(0xFFFFD54F), Color(0xFFCFD8DC), Color(0xFFFFB27A))[i], RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                        )
                    }
                }
            }
        }
    }
}

/** 남은 시간: "3일 4시간" / "5시간 12분" / "12분" */
private fun leftText(ms: Long): String {
    val m = (ms / 60_000L).coerceAtLeast(0)
    val d = m / 1440; val h = (m % 1440) / 60; val mm = m % 60
    return when {
        d > 0 -> tr("${d}일 ${h}시간", "${d}d ${h}h", zh = "${d}天${h}小时", ja = "${d}日${h}時間", th = "${d} วัน ${h} ชม.", vi = "${d} ngày ${h} giờ", id = "${d} hr ${h} j", hi = "${d} दिन ${h} घंटे", ar = "${d} ي ${h} س", es = "${d} d ${h} h", fr = "${d} j ${h} h", de = "${d} T ${h} Std", pt = "${d} d ${h} h", ru = "${d} д ${h} ч", tw = "${d}天${h}小時")
        h > 0 -> tr("${h}시간 ${mm}분", "${h}h ${mm}m", zh = "${h}小时${mm}分", ja = "${h}時間${mm}分", th = "${h} ชม. ${mm} นาที", vi = "${h} giờ ${mm} phút", id = "${h} j ${mm} m", hi = "${h} घंटे ${mm} मिनट", ar = "${h} س ${mm} د", es = "${h} h ${mm} min", fr = "${h} h ${mm} min", de = "${h} Std ${mm} Min", pt = "${h} h ${mm} min", ru = "${h} ч ${mm} мин", tw = "${h}小時${mm}分")
        else -> tr("${mm}분", "${mm}m", zh = "${mm}分", ja = "${mm}分", th = "${mm} นาที", vi = "${mm} phút", id = "${mm} m", hi = "${mm} मिनट", ar = "${mm} د", es = "${mm} min", fr = "${mm} min", de = "${mm} Min", pt = "${mm} min", ru = "${mm} мин", tw = "${mm}分")
    }
}

/** 📅 주간 랭킹: 남은 시간 · 보상표 · 내 순위/예상 보상 · TOP 100 */
private fun androidx.compose.foundation.lazy.LazyListScope.weeklyRankingItems(
    w: WeeklyRanking?, myUid: String, onCard: (RankedPlayer) -> Unit, push: @Composable () -> Unit = {},
) {
    item { WeeklyRankingHeader(w, myUid, onCard, push) }
    if (w == null) return
    items(w.rows) { row ->
        val r = row.ranked()
        RankingRow(r, me = row.uid == myUid) { onCard(r) }
    }
    // TOP 100 밖이면 내 순위와 위아래 2명 (누적 랭킹과 같음)
    if (w.myRank != null && w.around.isNotEmpty()) {
        item {
            Spacer(Modifier.height(10.dp))
            Text(
                tr("📍 내 순위: ${w.myRank}위", "📍 My rank: #${w.myRank}", zh = "📍 我的排名：第 ${w.myRank} 名", hi = "📍 मेरी रैंक: #${w.myRank}", es = "📍 Mi puesto: #${w.myRank}", fr = "📍 Mon rang : #${w.myRank}", ar = "📍 ترتيبي: #${w.myRank}", de = "📍 Mein Platz: #${w.myRank}", pt = "📍 Minha posição: #${w.myRank}", ru = "📍 Моё место: #${w.myRank}", ja = "📍 自分の順位：${w.myRank}位", th = "📍 อันดับของฉัน: #${w.myRank}", vi = "📍 Hạng của tôi: #${w.myRank}", id = "📍 Peringkatku: #${w.myRank}", tw = "📍 我的排名：第 ${w.myRank} 名"),
                fontWeight = FontWeight.Bold, color = Ui.text,
            )
            Spacer(Modifier.height(4.dp))
        }
        items(w.around) { row ->
            val r = row.ranked()
            RankingRow(r, me = row.uid == myUid) { onCard(r) }
        }
    }
}

/** 📅 주간 랭킹 윗부분 (설명 · 지난주 TOP 3 · 남은 시간/내 순위 · 알림). 순위 줄은 [weeklyRankingItems]가 따로 */
@Composable
private fun WeeklyRankingHeader(w: WeeklyRanking?, myUid: String, onCard: (RankedPlayer) -> Unit, push: @Composable () -> Unit) {
    Column {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000L); now = System.currentTimeMillis() } }
    Text(
        LimitedText.weeklyIntro(LocalClock.weekdayTime(LocalClock.weekStart(now))),
        fontSize = 12.sp, color = Ui.text.copy(alpha = 0.8f), lineHeight = 16.sp,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        LimitedText.weeklyReward(LocalClock.weekdayTime(LocalClock.nextWeeklyReward(now))),
        fontSize = 11.sp, color = Ui.text.copy(alpha = 0.7f), lineHeight = 15.sp,
    )
    if (w == null) {
        Spacer(Modifier.height(10.dp))
        Text(tr("불러오는 중…", "Loading…", zh = "加载中…", es = "Cargando…", fr = "Chargement…", de = "Lädt…", pt = "Carregando…", ru = "Загрузка…", ja = "読み込み中…", th = "กำลังโหลด…", vi = "Đang tải…", id = "Memuat…", hi = "लोड हो रहा है…", ar = "جارٍ التحميل…", tw = "載入中…"),
            fontSize = 13.sp, color = Ui.text.copy(alpha = 0.6f))
        return
    }
    // 🏆 지난주 TOP 3
    if (w.lastTop.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        LastWeekPodium(w.lastTop, myUid, onCard)
    }
    Spacer(Modifier.height(8.dp))
    // 남은 시간 + 내 이번 주 순위 · 예상 보상
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color(0xFFFFF3C4), Color(0xFFFFE1F0))), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            tr("⏳ 마감까지 ${leftText(w.endsAt - now)} 남음", "⏳ Ends in ${leftText(w.endsAt - now)}",
                zh = "⏳ 距离截止还有 ${leftText(w.endsAt - now)}", es = "⏳ Termina en ${leftText(w.endsAt - now)}", fr = "⏳ Fin dans ${leftText(w.endsAt - now)}",
                de = "⏳ Endet in ${leftText(w.endsAt - now)}", pt = "⏳ Termina em ${leftText(w.endsAt - now)}", ru = "⏳ До конца ${leftText(w.endsAt - now)}",
                ja = "⏳ 締め切りまであと${leftText(w.endsAt - now)}", th = "⏳ ปิดในอีก ${leftText(w.endsAt - now)}", vi = "⏳ Kết thúc sau ${leftText(w.endsAt - now)}", id = "⏳ Berakhir dalam ${leftText(w.endsAt - now)}", hi = "⏳ ${leftText(w.endsAt - now)} में खत्म", ar = "⏳ ينتهي خلال ${leftText(w.endsAt - now)}", tw = "⏳ 距離截止還有 ${leftText(w.endsAt - now)}"),
            fontWeight = FontWeight.Black, color = Color(0xFF8A5A00), fontSize = 14.sp,
        )
        Spacer(Modifier.height(2.dp))
        val r = w.myRank
        Text(
            if (r == null) tr("📍 이번 주 아직 대전 기록이 없어요. 한 판 하고 순위에 올라 보세요!", "📍 No battles yet this week. Play one to get on the board!",
                zh = "📍 本周还没有对战记录。打一局上榜吧！", es = "📍 Aún no has jugado esta semana. ¡Juega para aparecer!", fr = "📍 Pas encore de combat cette semaine. Joue pour apparaître !",
                de = "📍 Diese Woche noch kein Duell. Spiel eins, um aufzutauchen!", pt = "📍 Nenhuma batalha nesta semana. Jogue para aparecer!",
                ru = "📍 На этой неделе ещё нет боёв. Сыграйте, чтобы попасть в рейтинг!", ja = "📍 今週はまだ対戦がありません。1戦してランクインしよう！", th = "📍 สัปดาห์นี้ยังไม่ได้แข่ง เล่นสักตาเพื่อขึ้นกระดาน!", vi = "📍 Tuần này chưa đấu trận nào. Chơi một trận để lên bảng!", id = "📍 Belum ada laga minggu ini. Main satu untuk masuk papan!", hi = "📍 इस हफ़्ते अभी कोई मुकाबला नहीं। बोर्ड पर आने के लिए एक खेलें!", ar = "📍 لا مباريات بعد هذا الأسبوع. العب واحدة لتظهر في اللوحة!", tw = "📍 本週還沒有對戰記錄。打一局上榜吧！")
            else tr("📍 내 순위: ${r}위 · ${weekPtsText(w.myPts)}", "📍 My rank: #$r · ${weekPtsText(w.myPts)}",
                zh = "📍 我的排名：第 $r 名 · ${weekPtsText(w.myPts)}", es = "📍 Mi puesto: #$r · ${weekPtsText(w.myPts)}", fr = "📍 Mon rang : #$r · ${weekPtsText(w.myPts)}",
                de = "📍 Mein Platz: #$r · ${weekPtsText(w.myPts)}", pt = "📍 Minha posição: #$r · ${weekPtsText(w.myPts)}", ru = "📍 Моё место: #$r · ${weekPtsText(w.myPts)}",
                ja = "📍 自分の順位：${r}位 · ${weekPtsText(w.myPts)}", th = "📍 อันดับของฉัน: #${r} · ${weekPtsText(w.myPts)}", vi = "📍 Hạng của tôi: #${r} · ${weekPtsText(w.myPts)}", id = "📍 Peringkatku: #${r} · ${weekPtsText(w.myPts)}", hi = "📍 मेरी रैंक: #${r} · ${weekPtsText(w.myPts)}", ar = "📍 ترتيبي: #${r} · ${weekPtsText(w.myPts)}", tw = "📍 我的排名：第 ${r} 名 · ${weekPtsText(w.myPts)}"),
            fontWeight = FontWeight.Bold, color = Ui.text, fontSize = 13.sp,
        )
        if (r != null) {
            Text(
                if (w.myCoins > 0) tr("이대로 끝나면 💰 ${w.myCoins} 받아요!", "Finish like this and get 💰 ${w.myCoins}!",
                    zh = "保持这样就能获得 💰 ${w.myCoins}！", es = "¡Si terminas así, ganas 💰 ${w.myCoins}!", fr = "Finis comme ça et gagne 💰 ${w.myCoins} !",
                    de = "So ins Ziel: 💰 ${w.myCoins}!", pt = "Terminando assim, ganha 💰 ${w.myCoins}!", ru = "Так держать — получите 💰 ${w.myCoins}!", ja = "このままなら💰 ${w.myCoins}もらえる！", th = "จบแบบนี้รับ 💰 ${w.myCoins}!", vi = "Giữ vậy đến cuối để nhận 💰 ${w.myCoins}!", id = "Selesai begini dapat 💰 ${w.myCoins}!", hi = "ऐसे ही खत्म करें और पाएँ 💰 ${w.myCoins}!", ar = "أنهِ هكذا واحصل على 💰 ${w.myCoins}!", tw = "保持這樣就能獲得 💰 ${w.myCoins}！")
                else tr("랜덤 매칭이나 점수 걸린 친구 대전을 1판만 해도 💰50! TOP 100(이번 주 0점 초과)이면 더 많이 받아요", "Play 1 random or ranked friend battle for 💰50! Reach the TOP 100 (over 0 pts) for more",
                    zh = "随机匹配或计分好友对战打 1 局就有 💰50！进入 TOP 100（本周分数大于 0）奖励更多", es = "¡Juega 1 batalla aleatoria o con amigos por puntos y gana 💰50! En el TOP 100 (más de 0 pts) ganas más", fr = "Fais 1 combat aléatoire ou entre amis avec points pour 💰50 ! Dans le TOP 100 (plus de 0 pt), c'est plus",
                    de = "1 Zufalls- oder Freundesduell um Punkte = 💰50! In den TOP 100 (über 0 Pkt) gibt's mehr", pt = "Jogue 1 batalha aleatória ou com amigo valendo pontos e ganhe 💰50! No TOP 100 (mais de 0 pts) ganha mais", ru = "Сыграйте 1 случайный бой или бой с другом на очки — 💰50! В ТОП-100 (больше 0 очков) — больше",
                    ja = "ランダムマッチかポイントを賭けた友だち対戦を1回で💰50！TOP100（今週0点より多い）ならもっと", th = "แข่งแบบสุ่มหรือแข่งเดิมพันแต้มกับเพื่อน 1 ครั้งรับ 💰50! ติด TOP 100 (แต้มมากกว่า 0) ได้มากกว่า", vi = "Chơi 1 trận ngẫu nhiên hoặc đấu bạn có cược điểm để nhận 💰50! Vào TOP 100 (hơn 0 điểm) nhận nhiều hơn", id = "Main 1 laga acak atau laga teman berpoin dapat 💰50! Masuk TOP 100 (lebih dari 0 poin) dapat lebih", hi = "💰50 के लिए 1 रैंडम या अंकों वाला दोस्त मुकाबला खेलें! और ज़्यादा के लिए TOP 100 (0 अंक से ऊपर) में आएँ", ar = "العب مباراة عشوائية أو مباراة أصدقاء بنقاط واحدة لتحصل على 💰50! وادخل أفضل 100 (فوق 0 نقطة) لتحصل على أكثر", tw = "隨機配對或計分好友對戰打 1 局就有 💰50！進入 TOP 100（本週分數大於 0）獎勵更多"),
                fontSize = 12.sp, color = Ui.text.copy(alpha = 0.75f),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    push()
    Spacer(Modifier.height(6.dp))
    if (w.rows.isEmpty()) {
        Text(tr("이번 주 첫 1위의 주인공이 되어 보세요! 🏆", "Be this week's first #1! 🏆", zh = "成为本周第一个第 1 名吧！🏆", es = "¡Sé el primer #1 de la semana! 🏆", fr = "Sois le premier #1 de la semaine ! 🏆", de = "Werde die erste Nr. 1 der Woche! 🏆", pt = "Seja o primeiro #1 da semana! 🏆", ru = "Станьте первым #1 недели! 🏆", ja = "今週最初の1位になろう！🏆", th = "มาเป็นที่ 1 คนแรกของสัปดาห์นี้! 🏆", vi = "Hãy là người #1 đầu tiên tuần này! 🏆", id = "Jadilah #1 pertama minggu ini! 🏆", hi = "इस हफ़्ते के पहले #1 बनें! 🏆", ar = "كن أول #1 هذا الأسبوع! 🏆", tw = "成為本週第一個第 1 名吧！🏆"),
            fontSize = 13.sp, color = Ui.text.copy(alpha = 0.7f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    }

}

@Composable
private fun SoftCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Ui.card),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun BigButton(text: String, sub: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "big")
    val s by t.animateFloat(1f, 1.04f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "s")
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
        // 언어마다 설명 길이가 달라서 높이는 내용에 맞춰 늘어남 (최소 76dp)
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        modifier = modifier.fillMaxWidth().heightIn(min = 76.dp).scale(if (enabled) s else 1f),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, lineHeight = 26.sp)
            Text(sub, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun RulesDialog(onTutorial: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        dismissButton = { TextButton(onClick = onTutorial) { Text(tr("🎮 튜토리얼 해 보기", "🎮 Play the tutorial", ja = "🎮 チュートリアルをやる", zh = "🎮 玩教程", th = "🎮 เล่นบทสอน", vi = "🎮 Chơi hướng dẫn", id = "🎮 Main tutorial", hi = "🎮 ट्यूटोरियल खेलें", ar = "🎮 العب الدرس التعليمي", es = "🎮 Jugar el tutorial", fr = "🎮 Jouer le tutoriel", de = "🎮 Tutorial spielen", pt = "🎮 Jogar o tutorial", ru = "🎮 Пройти обучение", tw = "🎮 玩教學"), color = Ui.accent, fontWeight = FontWeight.Bold) } },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("알겠어요!", "Got it!", zh = "知道了！", hi = "समझ गया!", es = "¡Entendido!", fr = "Compris !", ar = "فهمت!", de = "Alles klar!", pt = "Entendi!", ru = "Понятно!", ja = "わかった！", th = "รับแล้ว!", vi = "Đã nhận!", id = "Siap!", tw = "知道了！")) } },
        title = { Text(tr("게임 규칙", "How to play", zh = "游戏规则", hi = "कैसे खेलें", es = "Cómo jugar", fr = "Règles du jeu", ar = "طريقة اللعب", de = "Spielregeln", pt = "Como jogar", ru = "Как играть", ja = "遊び方", th = "วิธีเล่น", vi = "Cách chơi", id = "Cara bermain", tw = "遊戲規則"), fontWeight = FontWeight.Black, fontSize = 24.sp) },
        text = {
            Text(
                tr(
"• 고양이와 햄스터가 각자 방울(세트) 2개에 1마리씩 들고 시작해요. 고양이가 먼저!\n\n",
"• Cats and hamsters each start with 2 bubbles (sets) holding 1 critter. Cats go first!\n\n",
zh = "• 猫咪和仓鼠各有 2 个泡泡（组），每个里有 1 只。猫咪先手！\n\n", hi = "• बिल्लियाँ और हैम्स्टर 2-2 बबल (सेट) से शुरू करते हैं, हर एक में 1 जीव। बिल्लियाँ पहले!\n\n", es = "• Gatos y hámsteres empiezan con 2 burbujas (grupos) de 1 bichito cada una. ¡Los gatos van primero!\n\n", fr = "• Chats et hamsters commencent avec 2 bulles (groupes) d’1 bestiole chacune. Les chats commencent !\n\n", ar = "• يبدأ كل من القطط والهامستر بفقاعتين (مجموعتين) في كل منهما مخلوق واحد. القطط تبدأ أولًا!\n\n", de = "• Katzen und Hamster starten mit je 2 Blasen (Gruppen) mit 1 Tierchen. Katzen beginnen!\n\n", pt = "• Gatos e hamsters começam com 2 bolhas (grupos) com 1 bichinho cada. Os gatos começam!\n\n", ru = "• Котики и хомяки начинают с 2 пузырями (группами) по 1 зверьку. Котики ходят первыми!\n\n", ja = "• ネコとハムスターはそれぞれ1匹入りのバブル（セット）2つから始めます。ネコが先攻！\n\n", th = "• แมวและแฮมสเตอร์เริ่มด้วยฟองคนละ 2 ฟอง (ชุด) ฟองละ 1 ตัว แมวเริ่มก่อน!\n\n", vi = "• Mèo và hamster mỗi bên có 2 bong bóng (bộ), mỗi cái 1 con. Mèo đi trước!\n\n", id = "• Kucing dan hamster masing-masing mulai dengan 2 gelembung (set) berisi 1 hewan. Kucing jalan duluan!\n\n", tw = "• 貓咪和倉鼠各有 2 個泡泡（組），每個裡有 1 隻。貓咪先手！\n\n",
) +
                    tr(
"• 내 차례에는 내 방울 하나를 골라요. 그 방울의 마리 수만큼\n",
"• On your turn, pick one of your bubbles. Add its critter count\n",
zh = "• 轮到你时，选一个自己的泡泡，把它的数量\n", hi = "• अपनी बारी में अपना एक बबल चुनें। उसकी गिनती जोड़ें\n", es = "• En tu turno, elige una de tus burbujas. Suma su número\n", fr = "• À ton tour, choisis une de tes bulles. Ajoute son nombre\n", ar = "• في دورك، اختر إحدى فقاعاتك وأضِف عددها\n", de = "• Wähle in deinem Zug eine deiner Blasen. Addiere ihre Anzahl\n", pt = "• Na sua vez, escolha uma de suas bolhas. Some o número dela\n", ru = "• В свой ход выберите свой пузырь. Прибавьте его число\n", ja = "• 自分の番に自分のバブルを1つ選び、その数を\n", th = "• ในตาของคุณ เลือกฟองของคุณ 1 ฟอง แล้วเอาจำนวนตัวในนั้นไปบวก\n", vi = "• Đến lượt, chọn một bong bóng của bạn. Cộng số con trong đó\n", id = "• Di giliranmu, pilih satu gelembungmu. Tambahkan jumlah hewannya\n", tw = "• 輪到你時，選一個自己的泡泡，把它的數量\n",
) +
                    tr("   ⚔️ 상대 방울에 더하거나 (공격)\n", "   ⚔️ to an opponent bubble (attack)\n", zh = "   ⚔️ 加到对手的泡泡上（攻击）\n", hi = "   ⚔️ विरोधी के बबल में (हमला)\n", es = "   ⚔️ a una burbuja rival (ataque)\n", fr = "   ⚔️ à une bulle adverse (attaque)\n", ar = "   ⚔️ إلى فقاعة الخصم (هجوم)\n", de = "   ⚔️ zu einer gegnerischen Blase (Angriff)\n", pt = "   ⚔️ a uma bolha rival (ataque)\n", ru = "   ⚔️ к пузырю соперника (атака)\n", ja = "   ⚔️ 相手のバブルに足す（攻撃）\n", th = "   ⚔️ ให้ฟองของคู่แข่ง (โจมตี)\n", vi = "   ⚔️ vào bong bóng đối thủ (tấn công)\n", id = "   ⚔️ ke gelembung lawan (serang)\n", tw = "   ⚔️ 加到對手的泡泡上（攻擊）\n") +
                    tr(
"   💪 내 다른 방울에 더할 수 있어요 (강화)\n\n",
"   💪 or to your other bubble (boost)\n\n",
zh = "   💪 或加到自己的另一个泡泡上（强化）\n\n", hi = "   💪 या अपने दूसरे बबल में (बूस्ट)\n\n", es = "   💪 o a tu otra burbuja (refuerzo)\n\n", fr = "   💪 ou à ton autre bulle (renfort)\n\n", ar = "   💪 أو إلى فقاعتك الأخرى (تقوية)\n\n", de = "   💪 oder zu deiner anderen Blase (Stärkung)\n\n", pt = "   💪 ou à sua outra bolha (reforço)\n\n", ru = "   💪 или к своему другому пузырю (усиление)\n\n", ja = "   💪 または自分のもう1つのバブルに足す（強化）\n\n", th = "   💪 หรือให้ฟองอีกฟองของคุณ (เสริม)\n\n", vi = "   💪 hoặc vào bong bóng kia của bạn (tăng cường)\n\n", id = "   💪 atau ke gelembungmu yang lain (perkuat)\n\n", tw = "   💪 或加到自己的另一個泡泡上（強化）\n\n",
) +
                    tr(
"• 방울이 5마리 이상이 되면 💥 펑! 터져서 0마리가 돼요.\n\n",
"• A bubble with 5 or more critters goes 💥 POP! and drops to 0.\n\n",
zh = "• 泡泡达到 5 只以上就会 💥 啪！破掉，变成 0。\n\n", hi = "• 5 या ज़्यादा होते ही बबल 💥 फट! जाता है और 0 हो जाता है।\n\n", es = "• Una burbuja con 5 o más hace 💥 ¡PUM! y vuelve a 0.\n\n", fr = "• Une bulle à 5 ou plus fait 💥 POP ! et retombe à 0.\n\n", ar = "• الفقاعة التي يصل عددها إلى 5 أو أكثر تنفجر 💥 بوب! وتصبح 0.\n\n", de = "• Eine Blase mit 5 oder mehr macht 💥 PLOPP! und fällt auf 0.\n\n", pt = "• Uma bolha com 5 ou mais faz 💥 POP! e volta a 0.\n\n", ru = "• Пузырь с 5 и больше — 💥 ХЛОП! и становится 0.\n\n", ja = "• 5匹以上になったバブルは 💥 パン！と割れて0になります。\n\n", th = "• ฟองที่มี 5 ตัวขึ้นไปจะ 💥 ป๊อป! แล้วเหลือ 0\n\n", vi = "• Bong bóng có từ 5 con trở lên sẽ 💥 BỤP! và về 0.\n\n", id = "• Gelembung berisi 5 hewan atau lebih akan 💥 POP! dan jadi 0.\n\n", tw = "• 泡泡達到 5 隻以上就會 💥 啪！破掉，變成 0。\n\n",
) +
                    tr(
"• 0마리 방울은 공격도 강화도 못 해요. 살리는 방법은 분할뿐!\n",
"• An empty bubble can’t be attacked or boosted. Only a split revives it!\n",
zh = "• 空泡泡不能被攻击或强化，只有分裂能救回它！\n", hi = "• खाली बबल पर हमला या बूस्ट नहीं हो सकता। उसे सिर्फ़ स्प्लिट ही बचा सकता है!\n", es = "• Una burbuja vacía no se puede atacar ni reforzar. ¡Solo una división la revive!\n", fr = "• Une bulle vide ne peut être ni attaquée ni renforcée. Seule une division la ranime !\n", ar = "• لا يمكن مهاجمة الفقاعة الفارغة أو تقويتها. وحده التقسيم يعيدها!\n", de = "• Eine leere Blase kann weder angegriffen noch gestärkt werden. Nur Teilen belebt sie wieder!\n", pt = "• Uma bolha vazia não pode ser atacada nem reforçada. Só uma divisão a revive!\n", ru = "• Пустой пузырь нельзя атаковать или усилить. Оживить его может только деление!\n", ja = "• 空のバブルは攻撃も強化もできません。復活は分割だけ！\n", th = "• ฟองว่างโจมตีหรือเสริมไม่ได้ ฟื้นได้ด้วยการแยกเท่านั้น!\n", vi = "• Bong bóng trống không thể bị tấn công hay tăng cường. Chỉ chia mới hồi sinh được!\n", id = "• Gelembung kosong tak bisa diserang atau diperkuat. Hanya belah yang bisa menghidupkannya!\n", tw = "• 空泡泡不能被攻擊或強化，只有分裂能救回它！\n",
) +
                    tr(
"   ✂️ 분할: 한 방울이 짝수(2·4마리)이고 다른 방울이 0일 때 반씩 나눠요.\n",
"   ✂️ Split: if one bubble has an even count (2 or 4) and the other is empty, halve it.\n",
zh = "   ✂️ 分裂：一个泡泡是偶数（2 或 4）且另一个为空时，平分成两半。\n", hi = "   ✂️ स्प्लिट: अगर एक बबल में सम संख्या (2 या 4) हो और दूसरा खाली हो, तो आधा-आधा बाँटें।\n", es = "   ✂️ División: si una burbuja tiene un número par (2 o 4) y la otra está vacía, pártela a la mitad.\n", fr = "   ✂️ Division : si une bulle a un nombre pair (2 ou 4) et que l’autre est vide, coupe-la en deux.\n", ar = "   ✂️ التقسيم: إذا كان في فقاعة عدد زوجي (2 أو 4) والأخرى فارغة، اقسمها نصفين.\n", de = "   ✂️ Teilen: Hat eine Blase eine gerade Zahl (2 oder 4) und die andere ist leer, halbiere sie.\n", pt = "   ✂️ Divisão: se uma bolha tem número par (2 ou 4) e a outra está vazia, divida ao meio.\n", ru = "   ✂️ Деление: если в одном пузыре чётное число (2 или 4), а другой пуст — разделите пополам.\n", ja = "   ✂️ 分割：片方が偶数（2か4）でもう片方が空なら、半分に分けます。\n", th = "   ✂️ แยก: ถ้าฟองหนึ่งมีจำนวนคู่ (2 หรือ 4) และอีกฟองว่าง ให้แบ่งครึ่ง\n", vi = "   ✂️ Chia: nếu một bong bóng có số chẵn (2 hoặc 4) và cái kia trống, chia đôi.\n", id = "   ✂️ Belah: jika satu gelembung berisi genap (2 atau 4) dan yang lain kosong, bagi dua.\n", tw = "   ✂️ 分裂：一個泡泡是偶數（2 或 4）且另一個為空時，平分成兩半。\n",
) +
                    tr(
"   ✂️ 분할은 한 게임에 한 사람당 최대 ${GameLogic.MAX_SPLITS}번까지!\n\n",
"   ✂️ Up to ${GameLogic.MAX_SPLITS} splits per player per game!\n\n",
zh = "   ✂️ 每人每局最多分裂 ${GameLogic.MAX_SPLITS} 次！\n\n", hi = "   ✂️ हर खिलाड़ी हर गेम में अधिकतम ${GameLogic.MAX_SPLITS} बार स्प्लिट!\n\n", es = "   ✂️ ¡Hasta ${GameLogic.MAX_SPLITS} divisiones por jugador y partida!\n\n", fr = "   ✂️ Jusqu’à ${GameLogic.MAX_SPLITS} divisions par joueur et par partie !\n\n", ar = "   ✂️ حتى ${GameLogic.MAX_SPLITS} تقسيمات لكل لاعب في كل مباراة!\n\n", de = "   ✂️ Bis zu ${GameLogic.MAX_SPLITS} Teilungen pro Spieler und Partie!\n\n", pt = "   ✂️ Até ${GameLogic.MAX_SPLITS} divisões por jogador por partida!\n\n", ru = "   ✂️ До ${GameLogic.MAX_SPLITS} делений на игрока за партию!\n\n", ja = "   ✂️ 分割は1人1ゲーム最大${GameLogic.MAX_SPLITS}回まで！\n\n", th = "   ✂️ แยกได้สูงสุด ${GameLogic.MAX_SPLITS} ครั้งต่อคนต่อเกม!\n\n", vi = "   ✂️ Mỗi người chia tối đa ${GameLogic.MAX_SPLITS} lần mỗi trận!\n\n", id = "   ✂️ Maksimal ${GameLogic.MAX_SPLITS} belah per pemain per laga!\n\n", tw = "   ✂️ 每人每局最多分裂 ${GameLogic.MAX_SPLITS} 次！\n\n",
) +
                    tr(
"• 내 방울 2개가 모두 터지면 져요.\n\n",
"• Lose both bubbles and you lose.\n\n",
zh = "• 两个泡泡都破掉就输了。\n\n", hi = "• दोनों बबल फट गए तो आप हार जाते हैं।\n\n", es = "• Si pierdes las dos burbujas, pierdes.\n\n", fr = "• Perds tes deux bulles et tu as perdu.\n\n", ar = "• إذا خسرت فقاعتيك تخسر المباراة.\n\n", de = "• Verlierst du beide Blasen, hast du verloren.\n\n", pt = "• Perdeu as duas bolhas, perdeu o jogo.\n\n", ru = "• Потеряли оба пузыря — проиграли.\n\n", ja = "• 2つのバブルが両方割れたら負けです。\n\n", th = "• ฟองหมดทั้ง 2 ฟองคือแพ้\n\n", vi = "• Mất cả 2 bong bóng là thua.\n\n", id = "• Kedua gelembung habis berarti kalah.\n\n", tw = "• 兩個泡泡都破掉就輸了。\n\n",
) +
                    tr(
"• 💖 부활물약(상점)이 있으면 터진 방울을 1마리로 살릴 수 있어요. 한 판에 최대 3번 (랜덤 매칭 1번)!\n\n",
"• 💖 Revive potions (shop) bring a popped bubble back with 1 critter. Up to 3 per game (1 in random matches)!\n\n",
zh = "• 💖 复活药水（商店）能让破掉的泡泡带着 1 只复活。每局最多 3 次（随机匹配 1 次）！\n\n", hi = "• 💖 रिवाइव पोशन (दुकान) फटे बबल को 1 जीव के साथ वापस लाता है। हर गेम में अधिकतम 3 (रैंडम मैच में 1)!\n\n", es = "• 💖 Las pociones de revivir (tienda) devuelven una burbuja reventada con 1 bichito. ¡Hasta 3 por partida (1 en aleatorias)!\n\n", fr = "• 💖 Les potions de résurrection (boutique) font revenir une bulle éclatée avec 1 bestiole. Jusqu’à 3 par partie (1 en aléatoire) !\n\n", ar = "• 💖 جرعات الإحياء (المتجر) تعيد الفقاعة المنفجرة بمخلوق واحد. حتى 3 في كل مباراة (1 في العشوائية)!\n\n", de = "• 💖 Wiederbelebungstränke (Shop) holen eine geplatzte Blase mit 1 Tierchen zurück. Bis zu 3 pro Partie (1 im Zufallsmatch)!\n\n", pt = "• 💖 Poções de reviver (loja) trazem de volta uma bolha estourada com 1 bichinho. Até 3 por partida (1 em aleatórias)!\n\n", ru = "• 💖 Зелья оживления (магазин) возвращают лопнувший пузырь с 1 зверьком. До 3 за партию (1 в случайном)!\n\n", ja = "• 💖 復活薬（ショップ）で割れたバブルを1匹で復活できます。1ゲーム最大3回（ランダムマッチは1回）！\n\n", th = "• 💖 ยาชุบชีวิต (ร้านค้า) ทำให้ฟองที่แตกกลับมาพร้อม 1 ตัว ใช้ได้สูงสุด 3 ครั้งต่อเกม (จับคู่สุ่ม 1 ครั้ง)!\n\n", vi = "• 💖 Thuốc hồi sinh (cửa hàng) đưa bong bóng đã vỡ trở lại với 1 con. Tối đa 3 lần mỗi trận (1 lần ở trận ngẫu nhiên)!\n\n", id = "• 💖 Ramuan hidup (toko) mengembalikan gelembung yang pecah dengan 1 hewan. Maks 3 per laga (1 di laga acak)!\n\n", tw = "• 💖 復活藥水（商店）能讓破掉的泡泡帶著 1 隻復活。每局最多 3 次（隨機配對 1 次）！\n\n",
) + WrapText.rule + "\n" +
                    tr(
"• 온라인 대전은 한 턴에 ${OnlineRepository.TURN_LIMIT_MS / 1000}초! 시간을 넘기면 패배예요.\n",
"• Online turns last ${OnlineRepository.TURN_LIMIT_MS / 1000}s. Run out of time and you lose.\n",
zh = "• 在线对战每回合 ${OnlineRepository.TURN_LIMIT_MS / 1000} 秒，超时即判负。\n", hi = "• ऑनलाइन हर चाल ${OnlineRepository.TURN_LIMIT_MS / 1000} सेकंड। समय खत्म तो हार।\n", es = "• En línea cada turno dura ${OnlineRepository.TURN_LIMIT_MS / 1000} s. Si se acaba el tiempo, pierdes.\n", fr = "• En ligne, chaque tour dure ${OnlineRepository.TURN_LIMIT_MS / 1000} s. Temps écoulé = défaite.\n", ar = "• مدة الدور عبر الإنترنت ${OnlineRepository.TURN_LIMIT_MS / 1000} ثانية. إذا انتهى الوقت تخسر.\n", de = "• Online dauert ein Zug ${OnlineRepository.TURN_LIMIT_MS / 1000} s. Zeit abgelaufen = verloren.\n", pt = "• Online, cada turno dura ${OnlineRepository.TURN_LIMIT_MS / 1000} s. Se o tempo acabar, você perde.\n", ru = "• Онлайн ход длится ${OnlineRepository.TURN_LIMIT_MS / 1000} с. Время вышло — поражение.\n", ja = "• オンラインの1ターンは${OnlineRepository.TURN_LIMIT_MS / 1000}秒。時間切れで負けです。\n", th = "• ออนไลน์ตาละ ${OnlineRepository.TURN_LIMIT_MS / 1000} วินาที หมดเวลาคือแพ้\n", vi = "• Mỗi lượt online ${OnlineRepository.TURN_LIMIT_MS / 1000} giây. Hết giờ là thua.\n", id = "• Giliran online ${OnlineRepository.TURN_LIMIT_MS / 1000} dtk. Waktu habis berarti kalah.\n", tw = "• 線上對戰每回合 ${OnlineRepository.TURN_LIMIT_MS / 1000} 秒，超時即判負。\n",
) +
                    tr(
                    "   상대가 작은·중간·큰 시계 햄스터를 썼다면 내 턴이 15·12·8초로 줄어요.\n" +
                        "• AI 대전의 내 턴: 쉬움 20초 · 보통 15초 · 어려움 8초. 시간을 넘기면 패배!\n\n",
                    "   If your opponent uses a Small, Medium or Big Time Hamster, your turn drops to 15, 12 or 8s.\n" +
                        "• Your turn vs AI: Easy 20s · Normal 15s · Hard 8s. Run out of time and you lose!\n\n",
                    zh = "   如果对手使用了绵羊、小狗或长颈鹿，你的回合会缩短为 12、15 或 8 秒。\n• AI 对战中你的回合：简单 20 秒 · 普通 15 秒 · 困难 8 秒。超时判负！\n\n",
                    hi = "   अगर विरोधी ने भेड़, पिल्ला या जिराफ़ इस्तेमाल किया, तो आपकी बारी 12, 15 या 8 सेकंड की होगी।\n• AI के खिलाफ आपकी बारी: आसान 20से · सामान्य 15से · कठिन 8से। समय खत्म तो हार!\n\n",
                    es = "   Si tu rival usa una oveja, un perrito o una jirafa, tu turno baja a 12, 15 o 8 s.\n• Tu turno contra la IA: Fácil 20 s · Normal 15 s · Difícil 8 s. ¡Si se acaba el tiempo, pierdes!\n\n",
                    fr = "   Si ton adversaire utilise un mouton, un chiot ou une girafe, ton tour passe à 12, 15 ou 8 s.\n• Ton tour contre l’IA : Facile 20 s · Normal 15 s · Difficile 8 s. Temps écoulé = défaite !\n\n",
                    ar = "   إذا استخدم خصمك خروفًا أو جروًا أو زرافة، يقل دورك إلى 15 أو 12 أو 8 ثوانٍ.\n• دورك ضد الذكاء الاصطناعي: سهل 20ث · عادي 15ث · صعب 8ث. إذا انتهى الوقت تخسر!\n\n",
                    de = "   Nutzt dein Gegner Schaf, Welpe oder Giraffe, sinkt dein Zug auf 12, 15 oder 8 s.\n• Dein Zug gegen die KI: Leicht 20 s · Normal 15 s · Schwer 8 s. Zeit abgelaufen = verloren!\n\n",
                    pt = "   Se o rival usar ovelha, cachorrinho ou girafa, seu turno cai para 12, 15 ou 8 s.\n• Seu turno contra a IA: Fácil 20 s · Normal 15 s · Difícil 8 s. Acabou o tempo, você perde!\n\n",
                    ru = "   Если соперник использует овечку, щенка или жирафа, ваш ход сокращается до 12, 15 или 8 с.\n• Ваш ход против ИИ: Легко 20 с · Нормально 15 с · Сложно 8 с. Время вышло — поражение!\n\n",
                    ja = "   相手がヒツジ・子イヌ・キリンを使うと、自分のターンが12・15・8秒になります。\n• AI対戦の自分のターン：かんたん20秒 · ふつう15秒 · むずかしい8秒。時間切れで負け！\n\n", th = "   ถ้าคู่แข่งใช้แฮมสเตอร์นาฬิกาเล็ก กลาง หรือใหญ่ ตาของคุณจะเหลือ 15, 12 หรือ 8 วินาที\n• ตาของคุณเมื่อเล่นกับ AI: ง่าย 20 วิ · ปกติ 15 วิ · ยาก 8 วิ หมดเวลาคือแพ้!\n\n", vi = "   Nếu đối thủ dùng Hamster đồng hồ Nhỏ, Vừa hay Lớn, lượt của bạn còn 15, 12 hoặc 8 giây.\n• Lượt của bạn khi đấu AI: Dễ 20s · Thường 15s · Khó 8s. Hết giờ là thua!\n\n", id = "   Jika lawan memakai Hamster Waktu Kecil, Sedang, atau Besar, giliranmu jadi 15, 12, atau 8 dtk.\n• Giliranmu lawan AI: Mudah 20 dtk · Normal 15 dtk · Sulit 8 dtk. Waktu habis berarti kalah!\n\n", tw = "   如果對手使用了綿羊、小狗或長頸鹿，你的回合會縮短為 12、15 或 8 秒。\n• AI 對戰中你的回合：簡單 20 秒 · 普通 15 秒 · 困難 8 秒。超時判負！\n\n",
                ) +
                    tr(
                        "• 계급: 1000점 이하 흙 → 구리(1001) → 은(1401) → 금(2001) → 루비(4001) → 사파이어(7001) → 다이아(10001) → 핑크다이아(50001)",
                        "• Ranks: Dirt (to 1000) → Copper (1001) → Silver (1401) → Gold (2001) → Ruby (4001) → Sapphire (7001) → Diamond (10001) → Pink Diamond (50001)",
                        zh = "• 等级：泥土（≤1000）→ 铜（1001）→ 银（1401）→ 金（2001）→ 红宝石（4001）→ 蓝宝石（7001）→ 钻石（10001）→ 粉钻（50001）",
                        hi = "• रैंक: मिट्टी (1000 तक) → कॉपर (1001) → सिल्वर (1401) → गोल्ड (2001) → रूबी (4001) → नीलम (7001) → डायमंड (10001) → पिंक डायमंड (50001)",
                        es = "• Rangos: Tierra (hasta 1000) → Cobre (1001) → Plata (1401) → Oro (2001) → Rubí (4001) → Zafiro (7001) → Diamante (10001) → Diamante rosa (50001)",
                        fr = "• Rangs : Terre (jusqu’à 1000) → Cuivre (1001) → Argent (1401) → Or (2001) → Rubis (4001) → Saphir (7001) → Diamant (10001) → Diamant rose (50001)",
                        ar = "• الرتب: تراب (حتى 1000) ← نحاس (1001) ← فضة (1401) ← ذهب (2001) ← ياقوت أحمر (4001) ← ياقوت أزرق (7001) ← ماس (10001) ← ماس وردي (50001)",
                        de = "• Ränge: Erde (bis 1000) → Kupfer (1001) → Silber (1401) → Gold (2001) → Rubin (4001) → Saphir (7001) → Diamant (10001) → Pinker Diamant (50001)",
                        pt = "• Ranks: Terra (até 1000) → Cobre (1001) → Prata (1401) → Ouro (2001) → Rubi (4001) → Safira (7001) → Diamante (10001) → Diamante rosa (50001)",
                        ru = "• Ранги: Земля (до 1000) → Медь (1001) → Серебро (1401) → Золото (2001) → Рубин (4001) → Сапфир (7001) → Алмаз (10001) → Розовый алмаз (50001)",
                        ja = "• ランク：土（〜1000）→ 銅（1001）→ 銀（1401）→ 金（2001）→ ルビー（4001）→ サファイア（7001）→ ダイヤ（10001）→ ピンクダイヤ（50001）", th = "• ระดับ: ดิน (ถึง 1000) → ทองแดง (1001) → เงิน (1401) → ทอง (2001) → ทับทิม (4001) → ไพลิน (7001) → เพชร (10001) → เพชรชมพู (50001)", vi = "• Hạng: Đất (đến 1000) → Đồng (1001) → Bạc (1401) → Vàng (2001) → Hồng ngọc (4001) → Lam ngọc (7001) → Kim cương (10001) → Kim cương hồng (50001)", id = "• Pangkat: Tanah (s.d. 1000) → Tembaga (1001) → Perak (1401) → Emas (2001) → Rubi (4001) → Safir (7001) → Berlian (10001) → Berlian Pink (50001)", tw = "• 等級：泥土（≤1000）→ 銅（1001）→ 銀（1401）→ 金（2001）→ 紅寶石（4001）→ 藍寶石（7001）→ 鑽石（10001）→ 粉鑽（50001）",
                    ),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ui.text,
            )
        },
    )
}

// ======================= 친구 대전 기다리기 =======================

@Composable
private fun FriendWaitScreen(code: String?, startedAt: Long, target: String?, waitMs: Long, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val left = ((waitMs - (now - startedAt)) / 1000).coerceAtLeast(0)
    val t = rememberInfiniteTransition(label = "friend")
    val swing by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "swing")

    fun shareText(c: String) = tr(
        "Bubble 냥햄대전에서 나랑 한 판 붙자! ⚔️🐱🐹\n대전 코드: $c\n${Invite.battleLink(c)}",
        "Battle me in Bubble: Cats vs Hamsters! ⚔️🐱🐹\nBattle code: $c\n${Invite.battleLink(c)}",
        zh = "来 Bubble 猫咪大战仓鼠和我对战吧！⚔️🐱🐹\n对战码：$c\n${Invite.battleLink(c)}",
        es = "¡Juega una partida conmigo en Bubble! ⚔️🐱🐹\nCódigo: $c\n${Invite.battleLink(c)}",
        fr = "Viens m’affronter dans Bubble ! ⚔️🐱🐹\nCode : $c\n${Invite.battleLink(c)}",
        de = "Spiel eine Runde Bubble gegen mich! ⚔️🐱🐹\nCode: $c\n${Invite.battleLink(c)}",
        pt = "Jogue uma partida de Bubble comigo! ⚔️🐱🐹\nCódigo: $c\n${Invite.battleLink(c)}",
        ru = "Сразись со мной в Bubble! ⚔️🐱🐹\nКод боя: $c\n${Invite.battleLink(c)}",
        ja = "Bubble で一緒に対戦しよう！⚔️🐱🐹\n対戦コード：$c\n${Invite.battleLink(c)}", th = "มาแข่งกับฉันใน Bubble: แมว vs แฮมสเตอร์! ⚔️🐱🐹\nรหัสแข่ง: ${c}\n${Invite.battleLink(c)}", vi = "Đấu với mình trong Bubble: Mèo vs Hamster! ⚔️🐱🐹\nMã trận: ${c}\n${Invite.battleLink(c)}", id = "Lawan aku di Bubble: Kucing vs Hamster! ⚔️🐱🐹\nKode tanding: ${c}\n${Invite.battleLink(c)}", hi = "Bubble: बिल्ली बनाम हैम्स्टर में मुझसे मुकाबला करो! ⚔️🐱🐹\nमुकाबला कोड: ${c}\n${Invite.battleLink(c)}", ar = "نازلني في Bubble: القطط ضد الهامستر! ⚔️🐱🐹\nرمز المباراة: ${c}\n${Invite.battleLink(c)}", tw = "來 Bubble 貓咪大戰倉鼠和我對戰吧！⚔️🐱🐹\n對戰碼：${c}\n${Invite.battleLink(c)}",
    )

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Critter(Side.CAT, Modifier.size(96.dp).offset(x = (swing * 10).dp))
            Text("👫", fontSize = 34.sp, modifier = Modifier.padding(horizontal = 10.dp))
            Critter(Side.HAMSTER, Modifier.size(96.dp).offset(x = (-swing * 10).dp))
        }
        Spacer(Modifier.height(20.dp))
        if (code == null) {
            CircularProgressIndicator(color = Ui.accent)
            Spacer(Modifier.height(10.dp))
            Text(tr("대전방을 만드는 중…", "Creating a room…", zh = "正在创建房间…", es = "Creando sala…", fr = "Création de la salle…", de = "Raum wird erstellt…", pt = "Criando sala…", ru = "Создаём комнату…", ja = "ルームを作成中…", th = "กำลังสร้างห้อง…", vi = "Đang tạo phòng…", id = "Membuat ruang…", hi = "कमरा बन रहा है…", ar = "جارٍ إنشاء الغرفة…", tw = "正在建立房間…"), color = Ui.text)
        } else if (target != null) {
            // ⚔️ 대전 요청: 상대가 수락할 때까지 기다림
            Text(
                tr("${target}님에게 대전을 신청했어요", "Battle request sent to $target", zh = "已向 ${target} 发起对战", es = "Desafío enviado a $target", ja = "${target}さんに対戦を申し込みました", th = "ส่งคำท้าถึง ${target} แล้ว", vi = "Đã gửi lời thách đấu tới ${target}", id = "Tantangan terkirim ke ${target}", hi = "${target} को मुकाबला अनुरोध भेजा", ar = "تم إرسال طلب مباراة إلى ${target}", fr = "Demande de combat envoyée à ${target}", de = "Duellanfrage an ${target} gesendet", pt = "Pedido de batalha enviado para ${target}", ru = "Вызов отправлен: ${target}", tw = "已向 ${target} 發起對戰"),
                fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ui.text, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            CircularProgressIndicator(color = Ui.accent)
            Spacer(Modifier.height(14.dp))
            Text(tr("수락을 기다리는 중", "Waiting for them to accept", zh = "等待对方接受", es = "Esperando respuesta", ja = "返事を待っています", th = "รอให้เขาตอบรับ", vi = "Đang chờ họ chấp nhận", id = "Menunggu dia menerima", hi = "उनके स्वीकार करने का इंतज़ार", ar = "بانتظار قبوله", fr = "En attente de son accord", de = "Warte auf Zusage", pt = "Esperando ele aceitar", ru = "Ждём, пока примет", tw = "等待對方接受") + ".".repeat(((now / 1000) % 4).toInt()) + "  ${left}" + tr("초", "s", zh = "秒", ja = "秒", th = "วิ", vi = "s", id = "dtk", hi = "से", ar = "ث", es = "s", fr = " s", de = " s", pt = " s", ru = " с", tw = "秒"), color = Ui.text.copy(alpha = 0.75f))
            Spacer(Modifier.height(8.dp))
            Text(
                tr("승리 +${OnlineRepository.FRIEND_WIN_POINTS}점 · 패배 -${OnlineRepository.FRIEND_LOSE_POINTS}점", "Win +${OnlineRepository.FRIEND_WIN_POINTS} · Lose -${OnlineRepository.FRIEND_LOSE_POINTS}", th = "ชนะ +${OnlineRepository.FRIEND_WIN_POINTS} · แพ้ -${OnlineRepository.FRIEND_LOSE_POINTS}", vi = "Thắng +${OnlineRepository.FRIEND_WIN_POINTS} · Thua -${OnlineRepository.FRIEND_LOSE_POINTS}", id = "Menang +${OnlineRepository.FRIEND_WIN_POINTS} · Kalah -${OnlineRepository.FRIEND_LOSE_POINTS}", hi = "जीत +${OnlineRepository.FRIEND_WIN_POINTS} · हार -${OnlineRepository.FRIEND_LOSE_POINTS}", ar = "فوز +${OnlineRepository.FRIEND_WIN_POINTS} · خسارة -${OnlineRepository.FRIEND_LOSE_POINTS}", zh = "胜 +${OnlineRepository.FRIEND_WIN_POINTS} · 负 -${OnlineRepository.FRIEND_LOSE_POINTS}", es = "Gana +${OnlineRepository.FRIEND_WIN_POINTS} · Pierde -${OnlineRepository.FRIEND_LOSE_POINTS}", fr = "Victoire +${OnlineRepository.FRIEND_WIN_POINTS} · Défaite -${OnlineRepository.FRIEND_LOSE_POINTS}", de = "Sieg +${OnlineRepository.FRIEND_WIN_POINTS} · Niederlage -${OnlineRepository.FRIEND_LOSE_POINTS}", pt = "Vitória +${OnlineRepository.FRIEND_WIN_POINTS} · Derrota -${OnlineRepository.FRIEND_LOSE_POINTS}", ru = "Победа +${OnlineRepository.FRIEND_WIN_POINTS} · Поражение -${OnlineRepository.FRIEND_LOSE_POINTS}", ja = "勝ち +${OnlineRepository.FRIEND_WIN_POINTS} · 負け -${OnlineRepository.FRIEND_LOSE_POINTS}", tw = "勝 +${OnlineRepository.FRIEND_WIN_POINTS} · 負 -${OnlineRepository.FRIEND_LOSE_POINTS}"),
                fontSize = 13.sp, color = Ui.accent, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            )
        } else {
            Text(tr("친구에게 링크를 보내 주세요", "Send this link to a friend", zh = "把链接发给朋友", es = "Envía este enlace a un amigo", fr = "Envoie ce lien à un ami", de = "Schick diesen Link an einen Freund", pt = "Envie este link para um amigo", ru = "Отправьте ссылку другу", ja = "友だちにリンクを送ってください", th = "ส่งลิงก์นี้ให้เพื่อน", vi = "Gửi link này cho bạn bè", id = "Kirim link ini ke teman", hi = "यह लिंक दोस्त को भेजें", ar = "أرسل هذا الرابط إلى صديق", tw = "把連結發給朋友"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ui.text, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(
                code, fontSize = 32.sp, fontWeight = FontWeight.Black, color = Ui.primaryDark, letterSpacing = 4.sp,
                modifier = Modifier.background(Color.White, RoundedCornerShape(14.dp)).padding(horizontal = 18.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, shareText(code))
                    }
                    context.startActivity(android.content.Intent.createChooser(send, null))
                    com.bubble.game.analytics.Track.share("battle_link")
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
            ) { Text(tr("💬 링크 보내기", "💬 Send link", zh = "💬 发送链接", es = "💬 Enviar enlace", fr = "💬 Envoyer le lien", de = "💬 Link senden", pt = "💬 Enviar link", ru = "💬 Отправить ссылку", ja = "💬 リンクを送る", th = "💬 ส่งลิงก์", vi = "💬 Gửi link", id = "💬 Kirim link", hi = "💬 लिंक भेजें", ar = "💬 إرسال الرابط", tw = "💬 發送連結"), fontWeight = FontWeight.Bold) }
            TextButton(onClick = {
                clipboard.setText(androidx.compose.ui.text.AnnotatedString(Invite.battleLink(code)))
                copied = true
            }) {
                Text(
                    if (copied) tr("✅ 링크를 복사했어요", "✅ Link copied", zh = "✅ 链接已复制", hi = "✅ लिंक कॉपी हो गया", es = "✅ Enlace copiado", fr = "✅ Lien copié", ar = "✅ تم نسخ الرابط", de = "✅ Link kopiert", pt = "✅ Link copiado", ru = "✅ Ссылка скопирована", ja = "✅ リンクをコピーしました", th = "✅ คัดลอกลิงก์แล้ว", vi = "✅ Đã sao chép link", id = "✅ Link disalin", tw = "✅ 連結已複製")
                    else tr("🔗 링크 복사", "🔗 Copy link", zh = "🔗 复制链接", es = "🔗 Copiar enlace", fr = "🔗 Copier le lien", de = "🔗 Link kopieren", pt = "🔗 Copiar link", ru = "🔗 Скопировать ссылку", ja = "🔗 リンクをコピー", th = "🔗 คัดลอกลิงก์", vi = "🔗 Sao chép link", id = "🔗 Salin link", hi = "🔗 लिंक कॉपी करें", ar = "🔗 نسخ الرابط", tw = "🔗 複製連結"),
                    color = Ui.accent, fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(tr("친구를 기다리는 중", "Waiting for your friend", zh = "正在等待朋友", es = "Esperando a tu amigo", fr = "En attente de ton ami", de = "Warte auf deinen Freund", pt = "Esperando seu amigo", ru = "Ждём друга", ja = "友だちを待っています", th = "รอเพื่อนอยู่", vi = "Đang chờ bạn bè", id = "Menunggu temanmu", hi = "दोस्त का इंतज़ार", ar = "بانتظار صديقك", tw = "正在等待朋友") + ".".repeat(((now / 1000) % 4).toInt()) + "  %d:%02d".format(left / 60, left % 60), color = Ui.text.copy(alpha = 0.75f))
            Spacer(Modifier.height(8.dp))
            Text(
                tr(
                    "승리 +${OnlineRepository.FRIEND_WIN_POINTS}점 · 패배 -${OnlineRepository.FRIEND_LOSE_POINTS}점\n같은 친구와는 하루 ${OnlineRepository.FRIEND_RATED_PER_DAY}판까지 점수가 걸려요",
                    "Win +${OnlineRepository.FRIEND_WIN_POINTS} · Lose -${OnlineRepository.FRIEND_LOSE_POINTS}\nOnly ${OnlineRepository.FRIEND_RATED_PER_DAY} scored games per friend per day",
                    zh = "胜 +${OnlineRepository.FRIEND_WIN_POINTS} · 负 -${OnlineRepository.FRIEND_LOSE_POINTS}\n同一好友每天最多 ${OnlineRepository.FRIEND_RATED_PER_DAY} 局计分",
                    es = "Gana +${OnlineRepository.FRIEND_WIN_POINTS} · Pierde -${OnlineRepository.FRIEND_LOSE_POINTS}\nSolo ${OnlineRepository.FRIEND_RATED_PER_DAY} partidas con puntos por amigo al día",
                    fr = "Victoire +${OnlineRepository.FRIEND_WIN_POINTS} · Défaite -${OnlineRepository.FRIEND_LOSE_POINTS}\n${OnlineRepository.FRIEND_RATED_PER_DAY} parties notées max. par ami et par jour",
                    de = "Sieg +${OnlineRepository.FRIEND_WIN_POINTS} · Niederlage -${OnlineRepository.FRIEND_LOSE_POINTS}\nNur ${OnlineRepository.FRIEND_RATED_PER_DAY} gewertete Partien pro Freund und Tag",
                    pt = "Vitória +${OnlineRepository.FRIEND_WIN_POINTS} · Derrota -${OnlineRepository.FRIEND_LOSE_POINTS}\nSó ${OnlineRepository.FRIEND_RATED_PER_DAY} partidas valendo pontos por amigo por dia",
                    ru = "Победа +${OnlineRepository.FRIEND_WIN_POINTS} · Поражение -${OnlineRepository.FRIEND_LOSE_POINTS}\nНе больше ${OnlineRepository.FRIEND_RATED_PER_DAY} игр на очки с одним другом в день",
                    ja = "勝ち +${OnlineRepository.FRIEND_WIN_POINTS}点 · 負け -${OnlineRepository.FRIEND_LOSE_POINTS}点\n同じ友だちとは1日${OnlineRepository.FRIEND_RATED_PER_DAY}戦まで点数がかかります", th = "ชนะ +${OnlineRepository.FRIEND_WIN_POINTS} · แพ้ -${OnlineRepository.FRIEND_LOSE_POINTS}\nนับแต้มได้แค่ ${OnlineRepository.FRIEND_RATED_PER_DAY} เกมต่อเพื่อนต่อวัน", vi = "Thắng +${OnlineRepository.FRIEND_WIN_POINTS} · Thua -${OnlineRepository.FRIEND_LOSE_POINTS}\nChỉ ${OnlineRepository.FRIEND_RATED_PER_DAY} trận tính điểm mỗi bạn mỗi ngày", id = "Menang +${OnlineRepository.FRIEND_WIN_POINTS} · Kalah -${OnlineRepository.FRIEND_LOSE_POINTS}\nHanya ${OnlineRepository.FRIEND_RATED_PER_DAY} laga berpoin per teman per hari", hi = "जीत +${OnlineRepository.FRIEND_WIN_POINTS} · हार -${OnlineRepository.FRIEND_LOSE_POINTS}\nहर दोस्त के साथ दिन में सिर्फ़ ${OnlineRepository.FRIEND_RATED_PER_DAY} अंकों वाले गेम", ar = "فوز +${OnlineRepository.FRIEND_WIN_POINTS} · خسارة -${OnlineRepository.FRIEND_LOSE_POINTS}\n${OnlineRepository.FRIEND_RATED_PER_DAY} مباريات بنقاط فقط مع كل صديق يوميًا", tw = "勝 +${OnlineRepository.FRIEND_WIN_POINTS} · 負 -${OnlineRepository.FRIEND_LOSE_POINTS}\n同一好友每天最多 ${OnlineRepository.FRIEND_RATED_PER_DAY} 局計分",
                ),
                fontSize = 13.sp, color = Ui.accent, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(28.dp))
        OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(20.dp)) { Text(tr("취소", "Cancel", zh = "取消", hi = "रद्द करें", es = "Cancelar", fr = "Annuler", ar = "إلغاء", de = "Abbrechen", pt = "Cancelar", ru = "Отмена", ja = "キャンセル", th = "ยกเลิก", vi = "Hủy", id = "Batal", tw = "取消"), color = Ui.text) }
    }
}

// ======================= 매칭 중 =======================

@Composable
private fun MatchingScreen(startedAt: Long, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(500); now = System.currentTimeMillis() } }
    val sec = ((now - startedAt) / 1000).toInt()
    val t = rememberInfiniteTransition(label = "match")
    val swing by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "swing")

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Critter(Side.CAT, Modifier.size(110.dp).offset(x = (swing * 14).dp, y = (-kotlin.math.abs(swing) * 12).dp))
            Text("VS", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Ui.accent, modifier = Modifier.padding(horizontal = 12.dp))
            Critter(Side.HAMSTER, Modifier.size(110.dp).offset(x = (-swing * 14).dp, y = (-kotlin.math.abs(swing) * 12).dp))
        }
        Spacer(Modifier.height(28.dp))
        Text(tr("상대를 찾고 있어요", "Looking for an opponent", zh = "正在寻找对手", hi = "विरोधी ढूँढ रहे हैं", es = "Buscando rival", fr = "Recherche d’un adversaire", ar = "جارٍ البحث عن خصم", de = "Suche Gegner", pt = "Procurando um rival", ru = "Ищем соперника", ja = "相手を探しています", th = "กำลังหาคู่แข่ง", vi = "Đang tìm đối thủ", id = "Mencari lawan", tw = "正在尋找對手") + ".".repeat(sec % 4), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ui.text)
        Spacer(Modifier.height(6.dp))
        Text("%d:%02d".format(sec / 60, sec % 60), fontSize = 16.sp, color = Ui.text.copy(alpha = 0.7f))
        val left = ((OnlineRepository.MATCH_TIMEOUT_MS / 1000) - sec).coerceAtLeast(0)
        Spacer(Modifier.height(10.dp))
        Text(
            tr("${left}초 안에 상대가 없으면 🤖 AI와 대결해요", "No opponent in ${left}s? You'll face 🤖 AI",
                zh = "${left} 秒内没有对手，将与 🤖 AI 对战", hi = "${left} सेकंड में विरोधी नहीं मिला तो 🤖 AI से मुकाबला",
                es = "¿Sin rival en ${left} s? Jugarás contra 🤖 IA", fr = "Pas d’adversaire dans ${left} s ? Tu affronteras 🤖 l’IA",
                ar = "إذا لم يوجد خصم خلال ${left} ث ستواجه 🤖 الذكاء الاصطناعي", de = "Kein Gegner in ${left} s? Dann spielst du gegen 🤖 KI",
                pt = "Sem rival em ${left} s? Você enfrentará 🤖 IA", ru = "Нет соперника за ${left} с? Сыграете с 🤖 ИИ",
                ja = "${left}秒以内に相手がいなければ 🤖 AIと対戦します", th = "ไม่มีคู่แข่งใน ${left} วิ? จะเจอ 🤖 AI", vi = "Không có đối thủ trong ${left}s? Bạn sẽ đấu 🤖 AI", id = "Tak ada lawan dalam ${left} dtk? Kamu akan lawan 🤖 AI", tw = "${left} 秒內沒有對手，將與 🤖 AI 對戰"),
            fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ui.accent, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            tr("🔁 AI와 두는 동안에도 10분까지 사람 상대를 계속 찾아요", "🔁 We'll keep looking for a real opponent for up to 10 min while you play the AI",
                zh = "🔁 和 AI 对战时，也会继续寻找真人对手，最长 10 分钟", hi = "🔁 AI से खेलते समय भी 10 मिनट तक असली विरोधी खोजते रहेंगे",
                es = "🔁 Mientras juegas con la IA, seguimos buscando un rival real hasta 10 min", fr = "🔁 Pendant ta partie contre l’IA, on cherche encore un vrai adversaire jusqu’à 10 min",
                ar = "🔁 أثناء لعبك مع الذكاء الاصطناعي نواصل البحث عن خصم حقيقي حتى 10 دقائق", de = "🔁 Während du gegen die KI spielst, suchen wir bis zu 10 Min. weiter nach einem echten Gegner",
                pt = "🔁 Enquanto você joga com a IA, seguimos procurando um rival real por até 10 min", ru = "🔁 Пока вы играете с ИИ, мы ещё до 10 минут ищем живого соперника",
                ja = "🔁 AIと対戦している間も、最大10分まで人の相手をさがし続けます", th = "🔁 ระหว่างเล่นกับ AI เราจะหาคู่แข่งตัวจริงต่อได้ถึง 10 นาที",
                vi = "🔁 Trong lúc bạn đấu AI, chúng tôi vẫn tìm đối thủ thật tới 10 phút", id = "🔁 Selagi kamu lawan AI, kami terus cari lawan sungguhan hingga 10 menit", tw = "🔁 和 AI 對戰時，也會繼續尋找真人對手，最長 10 分鐘"),
            fontSize = 13.sp, color = Ui.text.copy(alpha = 0.75f), textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(20.dp)) { Text(tr("매칭 취소", "Cancel", zh = "取消", hi = "रद्द करें", es = "Cancelar", fr = "Annuler", ar = "إلغاء", de = "Abbrechen", pt = "Cancelar", ru = "Отмена", ja = "キャンセル", th = "ยกเลิก", vi = "Hủy", id = "Batal", tw = "取消"), color = Ui.text) }
    }
}

// ======================= 게임 =======================

/**
 * 대전 방울 크기: 기본 [max]에서, 주어진 칸 높이(위 미리보기 · 아래 이름표가 튀어나오는 몫 28dp 빼고)와
 * 폭(방울 2개)에 맞게 줄임. 너무 작아지지 않게 최소 72dp.
 */
internal fun bubbleFit(max: Dp, width: Dp, height: Dp): Dp =
    minOf(max, height - 28.dp, width / 2 - 12.dp).coerceAtLeast(72.dp)

/** 대전 화면 글자 크기 상한: 휴대폰 글꼴을 크게 해 둬도 글자가 방울 자리를 다 차지하지 않게 */
internal const val GAME_MAX_FONT_SCALE = 1.1f

@Composable
private fun GameScreen(vm: AppViewModel) {
    val d = androidx.compose.ui.platform.LocalDensity.current
    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, minOf(d.fontScale, GAME_MAX_FONT_SCALE)),
    ) { GameScreenBody(vm) }
}

@Composable
private fun GameScreenBody(vm: AppViewModel) {
    val liveRaw by vm.game.collectAsState()
    // ⏱ 시계 햄스터(소모품)는 모습을 바꾸지 않음: 그림은 기본 햄스터, 시작 때 알림만
    val live = remember(liveRaw) { liveRaw.copy(mySkin = liveRaw.mySkin.shownSkin(), opponentSkin = liveRaw.opponentSkin.shownSkin()) }
    // 🐹 대전 화면에서는 "나 = 햄스터, 상대 = 고양이"로 보여줌 (나가면 원래대로)
    com.bubble.game.game.SideLook.mySide = live.mySide
    DisposableEffect(Unit) { onDispose { com.bubble.game.game.SideLook.mySide = null } }
    // 화면에 보여주는 판: 방울이 날아가 부딪힐 때까지 바뀐 판을 잠깐 늦게 보여줌
    var g by remember { mutableStateOf(live) }
    val shots = remember { mutableStateListOf<FlyingShot>() }
    var landAt by remember { mutableLongStateOf(0L) }
    val centers = remember { mutableStateMapOf<String, androidx.compose.ui.geometry.Offset>() }
    var layerOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    // 방울 원 반지름(px) — 맞는 효과를 방울 크기에 맞춤
    val radii = remember { mutableStateMapOf<String, Float>() }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var firedShot by remember { mutableStateOf(live.lastShot?.id) }
    // 💰 복냥이 동전
    val coins = remember { mutableStateListOf<CoinPop>() }
    // 공격받았지만 안 터진 방울에 남는 캐릭터 흔적
    val marks = remember { mutableStateListOf<HitMark>() }
    var firedLucky by remember { mutableStateOf(live.lucky?.id) }
    // 💖 부활 효과
    val revives = remember { mutableStateListOf<ReviveBurst>() }
    var firedRevive by remember { mutableStateOf(live.lastShot?.takeIf { it.kind == ShotKind.REVIVE }?.id) }
    // 🫧 뽁뽁이 막기 효과
    val wrapBlocks = remember { mutableStateListOf<WrapBlock>() }
    // 📦 상자냥이 뽁뽁이를 챙김
    val boxes = remember { mutableStateListOf<BoxSaveBurst>() }
    var firedBox by remember { mutableStateOf(live.boxSave?.id) }

    /** [side]의 [from] 방울이 [to] 방울로 날아가는 효과 */
    fun fire(side: Side, from: Int, toOpp: Boolean, to: Int, pre: GameUi, split: Boolean = false) {
        val targetSide = if (toOpp) side.opponent else side
        val a = centers["$side$from"] ?: return
        val b = centers["$targetSide$to"] ?: return
        val count = pre.board.sets(side).getOrElse(from) { 0 }
        // 분할은 절반이 옆 방울로 날아감
        val power = if (split) count / 2 else count
        if (power <= 0) return
        val targetCount = pre.board.sets(targetSide).getOrElse(to) { 0 }
        // 🫧 터질 공격인데 상대가 뽁뽁이를 들고 있으면 막힘 (규칙과 같은 판단: 수를 두기 전 판 기준)
        val blocked = !split && toOpp && targetCount + power >= GameLogic.EXPLODE_AT && pre.board.wrapsLeft(targetSide) > 0
        shots += FlyingShot(
            key = System.nanoTime(),
            from = a - layerOrigin, to = b - layerOrigin,
            side = side, skin = if (side == pre.mySide) pre.mySkin else pre.opponentSkin,
            power = power, attack = toOpp, boom = !split && !blocked && targetCount + power >= GameLogic.EXPLODE_AT, split = split,
            toRadius = radii["$targetSide$to"] ?: 0f, toIndex = to, blocked = blocked,
        )
        landAt = System.currentTimeMillis() + SHOT_FLY_MS
        com.bubble.game.audio.Music.sfx(
            if (split) com.bubble.game.audio.Music.splitSfx(if (side == pre.mySide) pre.mySkin else pre.opponentSkin)
            else com.bubble.game.audio.Music.Sfx.SHOOT,
        )
    }

    LaunchedEffect(live) {
        val s = live.lastShot
        if (s == null) {
            firedShot = null
        } else if (s.id != firedShot) {
            firedShot = s.id
            when (s.kind) {
                // 내 더하기는 누를 때 이미 날렸으니 상대 수만
                ShotKind.ADD -> if (s.side != live.mySide) fire(s.side, s.from, s.toOpponent, s.to, g)
                // 분할: 가위로 싹둑 → 절반이 옆 방울로 날아감 (내 수·상대 수 모두)
                ShotKind.SPLIT -> fire(s.side, s.from, false, s.to, g, split = true)
                // 부활: 물약이 떨어져 깨지는 순간에 살아난 방울이 보이게
                ShotKind.REVIVE -> if (s.id != firedRevive) {
                    firedRevive = s.id
                    centers["${s.side}${s.to}"]?.let { at ->
                        revives += ReviveBurst(System.nanoTime(), at - layerOrigin, s.side, if (s.side == g.mySide) g.mySkin else g.opponentSkin, nine = s.nine, nineLeft = s.nineLeft, mine = s.side == g.mySide)
                        // 🐈‍⬛ 목숨 부활은 불꽃 소리
                        com.bubble.game.audio.Music.sfx(if (s.nine) com.bubble.game.audio.Music.Sfx.SPLIT_FIRE else com.bubble.game.audio.Music.Sfx.POTION)
                        landAt = System.currentTimeMillis() + REVIVE_DROP_MS
                    }
                }
            }
        }
        val wait = landAt - System.currentTimeMillis()
        if (wait > 0) delay(wait)
        g = live
    }

    // 보여주는 판이 바뀌는 순간(= 방울이 부딪힌 순간) 맞은 방울에서 동전이 튀어나옴
    LaunchedEffect(g.lucky) {
        val l = g.lucky ?: return@LaunchedEffect
        if (l.id == firedLucky) return@LaunchedEffect
        firedLucky = l.id
        val at = centers["${if (l.own) l.side else l.side.opponent}${l.to}"] ?: return@LaunchedEffect
        coins += CoinPop(System.nanoTime(), at - layerOrigin, mine = l.side == g.mySide, amount = l.coins)
        com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.coinSfx(if (l.side == g.mySide) g.mySkin else g.opponentSkin))
    }

    // 📦 막은 뒤(뽁뽁이 효과가 조금 지나고) 상자가 나와 뽁뽁이를 챙김
    LaunchedEffect(g.boxSave) {
        val bx = g.boxSave ?: return@LaunchedEffect
        if (bx.id == firedBox) return@LaunchedEffect
        firedBox = bx.id
        delay(450)
        val at = centers["${bx.side}${bx.index}"] ?: return@LaunchedEffect
        boxes += BoxSaveBurst(System.nanoTime(), at - layerOrigin, radii["${bx.side}${bx.index}"] ?: 0f, bx.wraps)
        com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.SPLIT_BOING)
    }

    var selected by remember { mutableStateOf<Int?>(null) }
    var confirmLeave by remember { mutableStateOf(false) }
    // ⏰ 상대 차례가 끝나고 내 차례가 되면 띵동
    var prevTurn by remember { mutableStateOf(g.turn) }
    LaunchedEffect(g.turn) {
        if (g.turn != prevTurn && g.turn == g.mySide && !g.finished) com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.TURN)
        prevTurn = g.turn
    }
    // 🔊 끝나면 승리/패배 징글 (한 판에 한 번)
    LaunchedEffect(g.finished, g.winner) {
        if (g.finished && g.winner != null) {
            com.bubble.game.audio.Music.sfx(if (g.winner == g.mySide) com.bubble.game.audio.Music.Sfx.WIN else com.bubble.game.audio.Music.Sfx.LOSE)
        }
    }

    // 차례가 바뀌거나 판이 바뀌면 선택 해제
    LaunchedEffect(g.turn, g.board) {
        val s = selected
        if (!g.myTurn || (s != null && g.board.sets(g.mySide)[s] == 0)) selected = null
    }
    BackHandler { if (g.finished) vm.leaveGame() else confirmLeave = true }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(100); now = System.currentTimeMillis() } }

    val me = g.mySide
    val opp = me.opponent
    val mine = g.board.sets(me)
    val theirs = g.board.sets(opp)
    val sel = selected
    val power = sel?.let { mine[it] } ?: 0

    val inFlight = landAt > now
    /** 내 방울을 날려서 치기 */
    fun shoot(from: Int, toOpp: Boolean, to: Int) {
        if (inFlight) return
        fire(me, from, toOpp, to, g)
        vm.play(Move.Add(from, toOpp, to))
        selected = null
    }

    fun previewFor(target: Int) = if (target + power >= GameLogic.EXPLODE_AT) tr("💥 펑!", "💥 POP!", zh = "💥 啪！", hi = "💥 फट!", es = "💥 ¡PUM!", fr = "💥 POP !", ar = "💥 بوب!", de = "💥 PLOPP!", pt = "💥 POP!", ru = "💥 ХЛОП!", ja = "💥 パン！", th = "💥 ป๊อป!", vi = "💥 BỤP!", id = "💥 POP!", tw = "💥 啪！") else "→ ${target + power}"

    Box(Modifier.fillMaxSize().onGloballyPositioned { layerOrigin = it.positionInRoot() }) {
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // 상대 방울을 치면 화면이 살짝 흔들림
                    val k = shake.value
                    translationX = kotlin.math.sin(k * 30f) * k * 7.dp.toPx()
                    translationY = kotlin.math.cos(k * 23f) * k * 4.dp.toPx()
                }
                .statusBarsPadding().navigationBarsPadding().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 상단 바
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { if (g.finished) vm.leaveGame() else confirmLeave = true }) {
                    Text(tr("← 나가기", "← Leave", zh = "← 离开", hi = "← छोड़ें", es = "← Salir", fr = "← Quitter", ar = "→ خروج", de = "← Verlassen", pt = "← Sair", ru = "← Выйти", ja = "← 退出", th = "← ออก", vi = "← Rời", id = "← Keluar", tw = "← 離開"), color = Ui.text)
                }
                // 🔁 AI와 두는 동안에도 사람 상대를 찾는 중 (잡히면 바로 넘어감)
                val bgUntil = vm.lobby.collectAsState().value.bgMatchUntil
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (bgUntil != null && g.aiLevel != null) BackgroundMatchChip(bgUntil, onCancel = vm::stopBackgroundMatch, compact = true)
                }
                // 👋 이모지 (사람끼리 온라인 대전만)
                // 🎓 튜토리얼에서도 보여서 직접 눌러 볼 수 있음 (첫 단계는 👋 안녕을 반짝여 안내)
                if ((g.canEmote || g.tutorial != null) && !g.finished) {
                    EmoteButton(
                        myTurn = g.turn == g.mySide, muted = g.emotesMuted, onSend = vm::sendEmote, onToggleMute = vm::toggleEmoteMute,
                        highlight = if (g.tutorialGreet) Emote.HI else null,
                        modifier = Modifier.onGloballyPositioned { c ->
                            // 🎓 튜토리얼 손가락이 가리킬 자리
                            centers["emote"] = c.positionInRoot() + androidx.compose.ui.geometry.Offset(c.size.width / 2f, c.size.height / 2f)
                            radii["emote"] = maxOf(c.size.width, c.size.height) / 2f // 🔦 튜토리얼 동그라미 크기
                        },
                    )
                    Spacer(Modifier.width(8.dp))
                }
                MusicToggle()
            }
            // 💬 말풍선은 이름표 줄에 끼지 않고 위에 겹쳐 뜸 (이름표 · 글자가 줄어들지 않게, 아래 방울 위로 그려지게 zIndex)
            Box(Modifier.zIndex(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerTag(opp, g.opponentName, g.opponentScore?.let { tr("${it}점", "${it} pts", zh = "${it} 分", hi = "${it} अंक", es = "${it} pts", fr = "${it} pts", ar = "${it} نقطة", de = "${it} Pkt", pt = "${it} pts", ru = "${it} очк.", ja = "${it}点", th = "${it} แต้ม", vi = "${it} điểm", id = "${it} poin", tw = "${it} 分") }, active = g.turn == opp && !g.finished, skin = g.opponentSkin, modifier = Modifier.weight(1f, fill = false), country = g.opponentCountry, score = if (g.aiLevel == null) g.opponentScore else null)
                Spacer(Modifier.width(8.dp))
                SplitCounter(g.board.splitsLeft(opp), compact = g.board.revivesLeft(opp) > 0 || g.board.wrapsLeft(opp) > 0 || Animal.RABBIT in g.opponentFx)
                ReviveCounter(g.board.revivesLeft(opp))
                WrapCounter(g.board.wrapsLeft(opp))
                if (Animal.RABBIT in g.opponentFx) RibbonBadge(g.opponentRibbons)
            }
            EmoteBubble(live.opponentEmote, mine = false, modifier = Modifier.align(Alignment.BottomEnd).offset(y = 40.dp))
            }
            // 방울 크기는 남는 공간에 맞춤 (화면이 짧거나 안내가 두 줄이어도 아래 버튼이 잘리지 않게)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val oppSize = bubbleFit(160.dp, maxWidth, maxHeight)
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                for (i in 0 until GameLogic.SET_COUNT) {
                    val target = sel != null && theirs[i] > 0
                    SetBubble(
                        side = opp,
                        count = theirs[i],
                        title = GameLogic.setName(i),
                        mode = if (target) BubbleMode.TARGET else BubbleMode.NORMAL,
                        size = oppSize,
                        skin = g.opponentSkin,
                        ribbons = g.opponentRibbons,
                        preview = if (target) previewFor(theirs[i]) else null,
                        explodeKey = g.explosion?.takeIf { it.side == opp && it.index == i }?.id,
                        boomSide = if (g.lastShot?.let { it.toOpponent && it.side == me } == true) me else opp,
                        boomSkin = if (g.lastShot?.let { it.toOpponent && it.side == me } == true) g.mySkin else g.opponentSkin,
                        onClick = if (target) ({ shoot(sel!!, true, i) }) else null,
                        modifier = Modifier.onGloballyPositioned { c ->
                            centers["$opp$i"] = c.positionInRoot() + androidx.compose.ui.geometry.Offset(c.size.width / 2f, c.size.height / 2f)
                            radii["$opp$i"] = minOf(c.size.width, c.size.height) / 2f * 0.92f
                        },
                    )
                }
            }
            }

            TurnBanner(g, sel != null)
            TurnTimer(g, now)

            BoxWithConstraints(Modifier.weight(1.07f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val mySize = bubbleFit(170.dp, maxWidth, maxHeight)
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                for (i in 0 until GameLogic.SET_COUNT) {
                    val isSel = sel == i
                    val boostTarget = sel != null && sel != i && mine[i] > 0
                    val pickable = g.myTurn && mine[i] > 0
                    SetBubble(
                        side = me,
                        count = mine[i],
                        title = GameLogic.setName(i),
                        mode = when {
                            isSel -> BubbleMode.SELECTED
                            boostTarget -> BubbleMode.TARGET
                            !pickable -> BubbleMode.DISABLED
                            else -> BubbleMode.NORMAL
                        },
                        size = mySize,
                        skin = g.mySkin,
                        ribbons = g.myRibbons,
                        preview = if (boostTarget) "💪 " + previewFor(mine[i]) else null,
                        explodeKey = g.explosion?.takeIf { it.side == me && it.index == i }?.id,
                        boomSide = if (g.lastShot?.let { it.toOpponent && it.side == opp } == true) opp else me,
                        boomSkin = if (g.lastShot?.let { it.toOpponent && it.side == opp } == true) g.opponentSkin else g.mySkin,
                        modifier = Modifier.onGloballyPositioned { c ->
                            centers["$me$i"] = c.positionInRoot() + androidx.compose.ui.geometry.Offset(c.size.width / 2f, c.size.height / 2f)
                            radii["$me$i"] = minOf(c.size.width, c.size.height) / 2f * 0.92f
                        },
                        onClick = when {
                            boostTarget -> ({ shoot(sel!!, false, i) })
                            pickable && !inFlight -> ({
                                if (!isSel) com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.SELECT)
                                selected = if (isSel) null else i
                            })
                            else -> null
                        },
                    )
                }
            }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.zIndex(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerTag(me, if (g.myName == tr("나", "Me", zh = "我", hi = "मैं", es = "Yo", fr = "Moi", ar = "أنا", de = "Ich", pt = "Eu", ru = "Я", ja = "自分", th = "ฉัน", vi = "Tôi", id = "Aku", tw = "我")) tr("나", "Me", zh = "我", hi = "मैं", es = "Yo", fr = "Moi", ar = "أنا", de = "Ich", pt = "Eu", ru = "Я", ja = "自分", th = "ฉัน", vi = "Tôi", id = "Aku", tw = "我") else g.myName + tr(" (나)", " (me)", zh = " (我)", hi = " (मैं)", es = " (yo)", fr = " (moi)", ar = " (أنا)", de = " (ich)", pt = " (eu)", ru = " (я)", ja = " (自分)", th = " (ฉัน)", vi = " (tôi)", id = " (aku)", tw = " (我)"), null, active = g.myTurn, skin = g.mySkin, modifier = Modifier.weight(1f, fill = false), country = g.myCountry, score = g.myScore)
                Spacer(Modifier.width(8.dp))
                SplitCounter(g.board.splitsLeft(me), compact = g.board.revivesLeft(me) > 0 || g.board.wrapsLeft(me) > 0 || g.myBoost || Animal.RABBIT in g.myFx)
                ReviveCounter(g.board.revivesLeft(me))
                WrapCounter(g.board.wrapsLeft(me))
                if (Animal.RABBIT in g.myFx) RibbonBadge(g.myRibbons)
                if (g.myBoost) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "🚀x3", fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color.White, maxLines = 1, softWrap = false,
                        modifier = Modifier.background(Brush.horizontalGradient(listOf(Ui.primary, Ui.accent)), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    )
                }
            }
            EmoteBubble(live.myEmote, mine = true, modifier = Modifier.align(Alignment.TopEnd).offset(y = (-40).dp))
            }

            // 분할 모양이 되면 버튼을 보여주고, 횟수를 다 썼으면 비활성화
            val splitsLeft = g.board.splitsLeft(me)
            val splitShape = sel != null && GameLogic.splitShapeOk(g.board, me, sel)
            AnimatedVisibility(splitShape, enter = fadeIn() + slideInVertically { it }) {
                Button(
                    onClick = { vm.play(Move.Split(sel!!)); selected = null },
                    enabled = splitsLeft > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.padding(top = 10.dp).onGloballyPositioned { c ->
                        // 🎓 튜토리얼 손가락이 가리킬 자리
                        centers["split"] = c.positionInRoot() + androidx.compose.ui.geometry.Offset(c.size.width / 2f, c.size.height / 2f)
                        radii["split"] = maxOf(c.size.width, c.size.height) / 2f // 🔦 튜토리얼 동그라미 크기
                    },
                ) {
                    Text(
                        if (splitsLeft > 0) tr(
"✂️ 분할하기 (${power / 2} + ${power / 2}) · 남은 ${splitsLeft}회",
"✂️ Split (${power / 2} + ${power / 2}) · ${splitsLeft} left",
zh = "✂️ 分裂 (${power / 2} + ${power / 2}) · 剩 ${splitsLeft} 次", hi = "✂️ स्प्लिट (${power / 2} + ${power / 2}) · ${splitsLeft} बाकी", es = "✂️ Dividir (${power / 2} + ${power / 2}) · quedan ${splitsLeft}", fr = "✂️ Diviser (${power / 2} + ${power / 2}) · ${splitsLeft} restantes", ar = "✂️ تقسيم (${power / 2} + ${power / 2}) · متبقٍ ${splitsLeft}", de = "✂️ Teilen (${power / 2} + ${power / 2}) · noch ${splitsLeft}", pt = "✂️ Dividir (${power / 2} + ${power / 2}) · restam ${splitsLeft}", ru = "✂️ Разделить (${power / 2} + ${power / 2}) · осталось ${splitsLeft}", ja = "✂️ 分割 (${power / 2} + ${power / 2}) · 残り${splitsLeft}回", th = "✂️ แยก (${power / 2} + ${power / 2}) · เหลือ ${splitsLeft}", vi = "✂️ Chia (${power / 2} + ${power / 2}) · còn ${splitsLeft}", id = "✂️ Belah (${power / 2} + ${power / 2}) · sisa ${splitsLeft}", tw = "✂️ 分裂 (${power / 2} + ${power / 2}) · 剩 ${splitsLeft} 次",
)
                        else tr("✂️ 분할 횟수를 모두 썼어요", "✂️ No splits left", zh = "✂️ 分裂次数已用完", hi = "✂️ स्प्लिट खत्म", es = "✂️ No quedan divisiones", fr = "✂️ Plus de divisions", ar = "✂️ لا تقسيمات متبقية", de = "✂️ Keine Teilungen mehr", pt = "✂️ Sem divisões restantes", ru = "✂️ Деления закончились", ja = "✂️ 分割回数を使い切りました", th = "✂️ แยกครบแล้ว", vi = "✂️ Hết lượt chia", id = "✂️ Belah sudah habis", tw = "✂️ 分裂次數已用完"),
                        fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    )
                }
            }
            // 부활물약: 터진 방울이 있고 물약이 남았으면 (선택 없이 바로 사용)
            val reviveTarget = (0 until GameLogic.SET_COUNT).firstOrNull { GameLogic.canRevive(g.board, me, it) }
            // 🎓 튜토리얼에선 물약 단계에서만 보여 줌
            AnimatedVisibility(g.myTurn && reviveTarget != null && TutorialScript.allowsRevive(g.tutorial), enter = fadeIn() + slideInVertically { it }) {
                Button(
                    onClick = { reviveTarget?.let { vm.play(Move.Revive(it)) }; selected = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5C8A)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.padding(top = 8.dp).onGloballyPositioned { c ->
                        centers["revive"] = c.positionInRoot() + androidx.compose.ui.geometry.Offset(c.size.width / 2f, c.size.height / 2f)
                        radii["revive"] = maxOf(c.size.width, c.size.height) / 2f // 🔦 튜토리얼 동그라미 크기
                    },
                ) {
                    Text(
                        tr(
"💖 ${GameLogic.setName(reviveTarget ?: 0)} 살리기 · 물약 ${g.board.revivesLeft(me)}개",
"💖 Revive ${GameLogic.setName(reviveTarget ?: 0)} · ${g.board.revivesLeft(me)} left",
zh = "💖 复活${GameLogic.setName(reviveTarget ?: 0)} · 剩 ${g.board.revivesLeft(me)} 瓶", hi = "💖 ${GameLogic.setName(reviveTarget ?: 0)} वापस लाएँ · ${g.board.revivesLeft(me)} बाकी", es = "💖 Revivir ${GameLogic.setName(reviveTarget ?: 0)} · quedan ${g.board.revivesLeft(me)}", fr = "💖 Ranimer ${GameLogic.setName(reviveTarget ?: 0)} · ${g.board.revivesLeft(me)} restantes", ar = "💖 إحياء ${GameLogic.setName(reviveTarget ?: 0)} · متبقٍ ${g.board.revivesLeft(me)}", de = "💖 ${GameLogic.setName(reviveTarget ?: 0)} wiederbeleben · noch ${g.board.revivesLeft(me)}", pt = "💖 Reviver ${GameLogic.setName(reviveTarget ?: 0)} · restam ${g.board.revivesLeft(me)}", ru = "💖 Оживить ${GameLogic.setName(reviveTarget ?: 0)} · осталось ${g.board.revivesLeft(me)}", ja = "💖 ${GameLogic.setName(reviveTarget ?: 0)}を復活 · 残り${g.board.revivesLeft(me)}個", th = "💖 ชุบชีวิต ${GameLogic.setName(reviveTarget ?: 0)} · เหลือ ${g.board.revivesLeft(me)}", vi = "💖 Hồi sinh ${GameLogic.setName(reviveTarget ?: 0)} · còn ${g.board.revivesLeft(me)}", id = "💖 Hidupkan ${GameLogic.setName(reviveTarget ?: 0)} · sisa ${g.board.revivesLeft(me)}", tw = "💖 復活${GameLogic.setName(reviveTarget ?: 0)} · 剩 ${g.board.revivesLeft(me)} 瓶",
),
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // 🔮 예언 햄스터: AI 대전 내 차례에 한 판 1번
            OracleBar(g, onHint = vm::oracleHint)
            Spacer(Modifier.height(8.dp))
            g.notice?.let {
                Text(it, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ui.danger, textAlign = TextAlign.Center)
            }
            // 최근 수 두 줄: 길면 말줄임 (아래 글이 늘어나 방울이 작아지지 않게)
            g.log.take(2).forEachIndexed { i, line ->
                Text(
                    line,
                    fontSize = if (i == 0) 15.sp else 13.sp,
                    fontWeight = if (i == 0) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = Ui.text.copy(alpha = if (i == 0) 1f else 0.55f),
                    textAlign = TextAlign.Center,
                    maxLines = if (i == 0) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        // 날아가는 방울들
        ShotLayer(
            shots,
            onImpact = { s ->
                // 🔊 맞는 소리: 터지면 펑, 아니면 통 (분할은 소리 없이)
                if (s.blocked) {
                    // 🫧 뽁뽁이가 감싸서 튕겨 냄
                    wrapBlocks += WrapBlock(System.nanoTime(), s.to, s.toRadius, s.from)
                    com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.WRAP)
                } else if (s.boom) com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.POP)
                else if (s.attack && !s.split) {
                    // 상대 방울에 캐릭터 흔적 (얼음·하트·발톱… 모습만)
                    val k = markKind(s.skin, s.side)
                    // 🚩 독립 햄스터면 무지개 깃발도 꽂힘
                    val landFlag = if (s.side == g.mySide) g.myLand else g.opponentLand
                    marks += HitMark(System.nanoTime(), s.to, k, landFlag)
                    com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.markSfx(k))
                } else if (!s.split) com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.HIT)
                if (s.attack || s.boom) scope.launch {
                    shake.snapTo(if (s.boom) 1f else 0.6f)
                    shake.animateTo(0f, tween(if (s.boom) 650 else 420))
                }
            },
            onDone = { s -> shots.remove(s) },
            target = { s ->
                val targetSide = if (s.attack) s.side.opponent else s.side
                val i = s.toIndex
                if (i < 0) null
                else centers["$targetSide$i"]?.let { (it - layerOrigin) to (radii["$targetSide$i"] ?: s.toRadius) }
            },
        )
        marks.forEach { m -> androidx.compose.runtime.key(m.key) { HitMarkFx(m) { marks.remove(it) } } }
        // 🔮 예언 힌트 화살표
        g.hint?.let { h -> if (g.myTurn && !inFlight) OracleHintFx(h, g.mySide, centers, radii, layerOrigin) }
        // 🎓 튜토리얼 손가락 안내
        g.tutorial?.let { step -> if (!g.finished && !inFlight) TutorialGuide(step, g.mySide, g.myTurn, selected, centers, layerOrigin, onSkip = { vm.finishTutorial(false) }, greet = g.tutorialGreet, radii = radii) }
        coins.forEach { c -> androidx.compose.runtime.key(c.key) { CoinPopFx(c) { coins.remove(it) } } }
        revives.forEach { r -> androidx.compose.runtime.key(r.key) { if (r.nine) NineLifeFx(r) { revives.remove(it) } else ReviveFx(r) { revives.remove(it) } } }
        wrapBlocks.forEach { w -> androidx.compose.runtime.key(w.key) { WrapBlockFx(w) { wrapBlocks.remove(it) } } }
        boxes.forEach { bx -> androidx.compose.runtime.key(bx.key) { BoxSaveFx(bx) { boxes.remove(it) } } }

        // 매칭되면 3초 동안 VS 소개 (나라·계급)
        var showVs by remember { mutableStateOf(false) }
        LaunchedEffect(g.gameId) {
            if (g.gameId != null && g.showIntro) {
                showVs = true
                delay(3_000)
                showVs = false
            }
        }
        AnimatedVisibility(showVs && !g.finished, enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut()) {
            // VS 소개: 장착 캐릭터 모습 + 이번 판에 쓴 ⏱ 시계 햄스터 안내 (myClock/opponentClock)
            VsIntro(g) { showVs = false }
        }

        // ⏱ 시계 햄스터 알림: 게임 시작 때 한 번 (VS 소개가 있으면 그다음에)
        var timeAlert by remember { mutableStateOf<Pair<Animal, Boolean>?>(null) }
        LaunchedEffect(g.gameId) {
            val mine = liveRaw.myClock
            val theirs = liveRaw.opponentClock
            if (g.gameId == null || (mine == null && theirs == null)) return@LaunchedEffect
            if (g.showIntro) delay(3_100)
            for ((a, isMine) in listOfNotNull(mine?.let { it to true }, theirs?.let { it to false })) {
                timeAlert = a to isMine
                delay(2_600)
                timeAlert = null
                delay(250)
            }
        }
        AnimatedVisibility(
            timeAlert != null && !g.finished,
            enter = fadeIn() + androidx.compose.animation.slideInVertically { -it },
            exit = fadeOut() + androidx.compose.animation.slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            val last = remember { mutableStateOf(timeAlert) }
            if (timeAlert != null) last.value = timeAlert
            last.value?.let { (a, isMine) -> TimeHamsterAlert(a, isMine) }
        }

        if (g.finished && g.winner != null && g.tutorial != null) {
            // 🎓 튜토리얼 끝: 펑 이펙트를 잠깐 보여 준 뒤 안내 + 보상
            var showDone by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { delay(1_200); showDone = true }
            val rewarded = vm.lobby.collectAsState().value.profile?.tutorialDone == true
            val canShop = vm.lobby.collectAsState().value.profile != null
            // 로그인 전이면 "로그인하고 보상 받기" · "로그인 없이 AI와 연습"
            val guest = vm.lobby.collectAsState().value.needsLogin
            val activity = LocalContext.current
            if (showDone) TutorialDone(
                alreadyRewarded = rewarded,
                canShop = canShop,
                onLogin = if (guest) ({ Track.tutorialChoice("login"); vm.finishTutorial(true); vm.signInWithGoogle(activity) }) else null,
                onPractice = if (guest) ({ Track.tutorialChoice("practice"); vm.finishTutorial(true); vm.startAiGame(AiLevel.EASY) }) else null,
                onClaim = { toShop -> vm.finishTutorial(true, toShop) },
            )
        } else if (g.finished && g.reason == "abort") {
            // 친구가 끝내 안 들어와 승패 없이 취소된 판
            AbortOverlay(onLobby = { vm.leaveGame() })
        } else if (g.finished && g.winner != null) {
            val activity = LocalContext.current as Activity
            val rewardedReady by AdManager.rewardedReady.collectAsState()
            var showRewardIntro by remember { mutableStateOf(false) }
            // 친구 대전은 광고로 점수를 돌려받을 수 없음 (서버도 거절)
            val lostOnline = g.online && !g.friend && g.winner != g.mySide && (g.scoreDelta ?: 0) < 0
            val canOfferReward = lostOnline && rewardedReady && vm.rewardTarget() != null
            val lobbyUi by vm.lobby.collectAsState()
            ResultOverlay(
                g,
                refCode = lobbyUi.profile?.refCode,
                rewardOffer = if (canOfferReward) minOf(OnlineRepository.AD_REFUND_POINTS, -(g.scoreDelta ?: 0)) else null,
                onLobby = {
                    if (canOfferReward) {
                        showRewardIntro = true
                    } else {
                        AdManager.maybeShowInterstitial(activity) { vm.leaveGame() }
                    }
                },
                onNextStage = g.stage?.takeIf { g.winner == g.mySide && it < com.bubble.game.game.Stages.all.size }?.let { n ->
                    { AdManager.maybeShowInterstitial(activity) { vm.nextStage(n + 1) } }
                },
                onAgain = {
                    val n = g.stage
                    val lv = g.aiLevel ?: AiLevel.NORMAL
                    if (n != null) AdManager.maybeShowInterstitial(activity) { vm.startStage(n) } else
                    AdManager.maybeShowInterstitial(activity) { vm.startAiGame(lv, again = true) }
                },
            )
            if (showRewardIntro) {
                RewardIntro(
                    points = minOf(OnlineRepository.AD_REFUND_POINTS, -(g.scoreDelta ?: 0)),
                    onSkip = { showRewardIntro = false; vm.leaveGame() },
                    onWatch = {
                        showRewardIntro = false
                        val target = vm.rewardTarget()
                        if (target == null) {
                            vm.leaveGame()
                        } else {
                            AdManager.showRewarded(
                                activity, target.first, target.second,
                                onEarned = vm::onAdRewardEarned,
                                onDone = vm::leaveGame,
                            )
                        }
                    },
                )
            }
        }
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(tr("게임에서 나갈까요?", "Leave the game?", zh = "要离开游戏吗？", hi = "गेम छोड़ना है?", es = "¿Salir de la partida?", fr = "Quitter la partie ?", ar = "هل تريد مغادرة المباراة؟", de = "Spiel verlassen?", pt = "Sair da partida?", ru = "Выйти из игры?", ja = "ゲームを退出しますか？", th = "ออกจากเกมไหม?", vi = "Rời trận?", id = "Keluar dari laga?", tw = "要離開遊戲嗎？")) },
            text = {
                Text(
                    when {
                        g.stage != null -> StageText.leave
                        g.scoredAi && g.noLossPenalty -> tr(
"지금 나가면 패배로 처리되지만 이 판은 감점이 없어요. 사람 상대는 계속 찾아요.",
"Leaving counts as a loss, but you won't lose points in this game. We'll keep looking for a real opponent.",
zh = "现在离开会判负，但这局不扣分。会继续为你寻找真人对手。", hi = "छोड़ने पर हार मानी जाएगी, पर इस गेम में अंक नहीं कटेंगे। असली विरोधी की खोज जारी रहेगी।", es = "Salir cuenta como derrota, pero en esta partida no pierdes puntos. Seguiremos buscando un rival real.", fr = "Partir compte comme une défaite, mais tu ne perds pas de points sur cette partie. On continue de chercher un vrai adversaire.", ar = "المغادرة تُحتسب خسارة، لكن لن تخسر نقاطًا في هذه المباراة. سنواصل البحث عن خصم حقيقي.", de = "Verlassen zählt als Niederlage, aber in dieser Partie verlierst du keine Punkte. Wir suchen weiter nach einem echten Gegner.", pt = "Sair conta como derrota, mas nesta partida você não perde pontos. Vamos continuar procurando um rival de verdade.", ru = "Выход — поражение, но очки в этой игре не снимут. Мы продолжим искать живого соперника.", ja = "退出すると負けになりますが、この対戦は減点なしです。人の相手は引き続きさがします。", th = "ออกตอนนี้นับเป็นแพ้ แต่ตานี้ไม่เสียแต้ม เราจะหาคู่แข่งตัวจริงต่อให้", vi = "Rời trận sẽ tính là thua, nhưng trận này không bị trừ điểm. Chúng tôi vẫn tiếp tục tìm đối thủ thật.", id = "Keluar dihitung kalah, tapi laga ini tak mengurangi poin. Kami tetap mencari lawan sungguhan.", tw = "現在離開會判負，但這局不扣分。會繼續為你尋找真人對手。",
)
                        g.scoredAi -> tr(
"지금 나가면 패배로 처리돼요 (${g.aiLevel!!.losePoints}점).",
"Leaving now counts as a loss (${g.aiLevel!!.losePoints} pts).",
zh = "现在离开将判负（${g.aiLevel!!.losePoints} 分）。", hi = "अभी छोड़ने पर हार मानी जाएगी (${g.aiLevel!!.losePoints} अंक)।", es = "Salir ahora cuenta como derrota (${g.aiLevel!!.losePoints} pts).", fr = "Partir maintenant compte comme une défaite (${g.aiLevel!!.losePoints} pts).", ar = "المغادرة الآن تُحتسب خسارة (${g.aiLevel!!.losePoints} نقطة).", de = "Jetzt zu gehen zählt als Niederlage (${g.aiLevel!!.losePoints} Pkt).", pt = "Sair agora conta como derrota (${g.aiLevel!!.losePoints} pts).", ru = "Выход сейчас — поражение (${g.aiLevel!!.losePoints} очк.).", ja = "今退出すると負けになります（${g.aiLevel!!.losePoints}点）。", th = "ออกตอนนี้นับเป็นแพ้ (${g.aiLevel!!.losePoints} แต้ม)", vi = "Rời bây giờ sẽ tính là thua (${g.aiLevel!!.losePoints} điểm).", id = "Keluar sekarang dihitung kalah (${g.aiLevel!!.losePoints} poin).", tw = "現在離開將判負（${g.aiLevel!!.losePoints} 分）。",
)
                        g.online -> tr(
"지금 나가면 기권패로 처리돼요 (-${OnlineRepository.LOSE_POINTS}점).",
"Leaving now counts as a forfeit (-${OnlineRepository.LOSE_POINTS} pts).",
zh = "现在离开将判为弃权（-${OnlineRepository.LOSE_POINTS} 分）。", hi = "अभी छोड़ने पर हार मानी जाएगी (-${OnlineRepository.LOSE_POINTS} अंक)।", es = "Salir ahora cuenta como abandono (-${OnlineRepository.LOSE_POINTS} pts).", fr = "Partir maintenant compte comme un abandon (-${OnlineRepository.LOSE_POINTS} pts).", ar = "المغادرة الآن تُحتسب انسحابًا (-${OnlineRepository.LOSE_POINTS} نقطة).", de = "Jetzt zu gehen zählt als Aufgabe (-${OnlineRepository.LOSE_POINTS} Pkt).", pt = "Sair agora conta como desistência (-${OnlineRepository.LOSE_POINTS} pts).", ru = "Выход сейчас — техническое поражение (-${OnlineRepository.LOSE_POINTS} очк.).", ja = "今退出すると棄権負けになります（-${OnlineRepository.LOSE_POINTS}点）。", th = "ออกตอนนี้นับเป็นยอมแพ้ (-${OnlineRepository.LOSE_POINTS} แต้ม)", vi = "Rời bây giờ sẽ tính là bỏ cuộc (-${OnlineRepository.LOSE_POINTS} điểm).", id = "Keluar sekarang dihitung menyerah (-${OnlineRepository.LOSE_POINTS} poin).", tw = "現在離開將判為棄權（-${OnlineRepository.LOSE_POINTS} 分）。",
)
                        else -> tr("연습 게임이 끝나요.", "This practice game will end.", zh = "这局练习将结束。", hi = "यह अभ्यास गेम खत्म हो जाएगा।", es = "Esta partida de práctica terminará.", fr = "Cette partie d’entraînement va se terminer.", ar = "ستنتهي مباراة التدريب هذه.", de = "Diese Übungspartie wird beendet.", pt = "Esta partida de treino vai terminar.", ru = "Тренировочная партия завершится.", ja = "この練習ゲームは終了します。", th = "เกมฝึกนี้จะจบลง", vi = "Trận tập này sẽ kết thúc.", id = "Laga latihan ini akan berakhir.", tw = "這局練習將結束。")
                    },
                )
            },
            confirmButton = { TextButton(onClick = { confirmLeave = false; vm.leaveGame() }) { Text(tr("나가기", "Leave", zh = "离开", hi = "छोड़ें", es = "Salir", fr = "Quitter", ar = "مغادرة", de = "Verlassen", pt = "Sair", ru = "Выйти", ja = "退出", th = "ออก", vi = "Rời", id = "Keluar", tw = "離開"), color = Ui.danger) } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text(tr("계속하기", "Keep playing", zh = "继续玩", hi = "खेलते रहें", es = "Seguir jugando", fr = "Continuer", ar = "متابعة اللعب", de = "Weiterspielen", pt = "Continuar jogando", ru = "Продолжить", ja = "続ける", th = "เล่นต่อ", vi = "Chơi tiếp", id = "Lanjut main", tw = "繼續玩")) } },
        )
    }
}

@Composable
private fun PlayerTag(
    side: Side,
    name: String,
    extra: String?,
    active: Boolean,
    skin: Animal? = null,
    modifier: Modifier = Modifier,
    country: String? = null,
    /** 점수가 있으면 계급 배지 표시 */
    score: Int? = null,
) {
    val t = rememberInfiniteTransition(label = "tag")
    val glow by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "glow")
    Row(
        modifier
            .background(
                if (active) Ui.gold.copy(alpha = 0.35f + glow * 0.4f) else Color.White.copy(alpha = 0.6f),
                RoundedCornerShape(50),
            )
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 캐릭터는 그림으로 보이니 이름표에는 닉네임만 (캐릭터 이름이 길면 줄이 깨져 아래 버튼이 화면 밖으로 밀림)
        Critter(side, Modifier.size(26.dp), skin = skin)
        if (country != null) Text(" " + Country.flag(country), fontSize = 15.sp, maxLines = 1, softWrap = false)
        Spacer(Modifier.width(6.dp))
        // 윗줄: 닉네임 (길면 말줄임) · 아랫줄: 계급 배지 + 점수 (줄바꿈 없음)
        Column(Modifier.weight(1f, fill = false)) {
            // 👑 왕관 햄스터: 이름 앞에 황금 왕관
            Text(
                if (skin == Animal.CROWN) "👑 $name" else name,
                color = if (skin == Animal.CROWN) Color(0xFFB8860B) else Ui.text, fontWeight = if (skin == Animal.CROWN) FontWeight.Black else FontWeight.SemiBold, fontSize = 14.sp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            )
            if (score != null || extra != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 점수 글이 없으면 배지가 남은 폭에 맞게 글자를 줄임 (좁을 때 "Kim c…"처럼 잘리지 않게)
                    if (score != null) {
                        if (extra == null) BoxWithConstraints { RankBadge(score, fitWidth = maxWidth) } else RankBadge(score)
                    }
                    if (extra != null) Text(" $extra", color = Ui.primaryDark, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun TurnBanner(g: GameUi, selecting: Boolean) {
    val text = when {
        g.tutorialGreet -> tr("👋 먼저 💬로 인사해요", "👋 Say hi with 💬 first", ja = "👋 まず💬であいさつ", zh = "👋 先用 💬 打个招呼", th = "👋 ทักทายด้วย 💬 ก่อน", vi = "👋 Chào bằng 💬 trước nhé", id = "👋 Sapa dulu dengan 💬", hi = "👋 पहले 💬 से नमस्ते कहें", ar = "👋 قل مرحبًا بـ 💬 أولًا", es = "👋 Saluda primero con 💬", fr = "👋 Dis d’abord bonjour avec 💬", de = "👋 Sag zuerst Hallo mit 💬", pt = "👋 Diga oi primeiro com 💬", ru = "👋 Сначала поздоровайтесь через 💬", tw = "👋 先用 💬 打個招呼")
        g.finished -> tr("게임 끝!", "Game over!", zh = "游戏结束！", hi = "गेम खत्म!", es = "¡Fin de la partida!", fr = "Partie terminée !", ar = "انتهت المباراة!", de = "Spiel vorbei!", pt = "Fim de jogo!", ru = "Игра окончена!", ja = "ゲーム終了！", th = "จบเกม!", vi = "Hết trận!", id = "Laga selesai!", tw = "遊戲結束！")
        g.busy && g.turn == g.mySide -> tr("보내는 중…", "Sending…", zh = "发送中…", hi = "भेज रहे हैं…", es = "Enviando…", fr = "Envoi…", ar = "جارٍ الإرسال…", de = "Sende…", pt = "Enviando…", ru = "Отправка…", ja = "送信中…", th = "กำลังส่ง…", vi = "Đang gửi…", id = "Mengirim…", tw = "發送中…")
        g.turn != g.mySide -> if (g.aiLevel != null) tr("AI가 생각 중… 🤔", "AI is thinking… 🤔", zh = "AI 正在思考… 🤔", hi = "AI सोच रहा है… 🤔", es = "La IA está pensando… 🤔", fr = "L’IA réfléchit… 🤔", ar = "الذكاء الاصطناعي يفكّر… 🤔", de = "Die KI denkt nach… 🤔", pt = "A IA está pensando… 🤔", ru = "ИИ думает… 🤔", ja = "AIが考え中… 🤔", th = "AI กำลังคิด… 🤔", vi = "AI đang suy nghĩ… 🤔", id = "AI sedang berpikir… 🤔", tw = "AI 正在思考… 🤔") else tr("상대가 고민 중이에요…", "Opponent is thinking…", zh = "对手正在思考…", hi = "विरोधी सोच रहा है…", es = "El rival está pensando…", fr = "L’adversaire réfléchit…", ar = "الخصم يفكّر…", de = "Der Gegner denkt nach…", pt = "O rival está pensando…", ru = "Соперник думает…", ja = "相手が考え中…", th = "คู่แข่งกำลังคิด…", vi = "Đối thủ đang suy nghĩ…", id = "Lawan sedang berpikir…", tw = "對手正在思考…")
        selecting -> tr("어디에 더할까요? 반짝이는 방울을 눌러요", "Where to add? Tap a glowing bubble", zh = "加到哪里？点一下闪光的泡泡", hi = "कहाँ जोड़ें? चमकते बबल पर टैप करें", es = "¿Dónde sumar? Toca una burbuja brillante", fr = "Où ajouter ? Touche une bulle qui brille", ar = "أين تضيف؟ اضغط على فقاعة متوهجة", de = "Wohin addieren? Tippe auf eine leuchtende Blase", pt = "Onde somar? Toque numa bolha brilhante", ru = "Куда добавить? Нажмите на светящийся пузырь", ja = "どこに足す？光っているバブルをタップ", th = "บวกที่ไหนดี? แตะฟองที่เรืองแสง", vi = "Cộng vào đâu? Chạm bong bóng phát sáng", id = "Tambah ke mana? Ketuk gelembung yang bersinar", tw = "加到哪裡？點一下閃光的泡泡")
        else -> tr("내 차례! 내 방울을 하나 골라요", "Your turn! Pick one of your bubbles", zh = "轮到你了！选一个你的泡泡", hi = "आपकी बारी! अपना एक बबल चुनें", es = "¡Tu turno! Elige una de tus burbujas", fr = "À toi ! Choisis une de tes bulles", ar = "دورك! اختر إحدى فقاعاتك", de = "Du bist dran! Wähle eine deiner Blasen", pt = "Sua vez! Escolha uma de suas bolhas", ru = "Ваш ход! Выберите свой пузырь", ja = "あなたの番！自分のバブルを1つ選んで", th = "ตาคุณแล้ว! เลือกฟองของคุณ 1 ฟอง", vi = "Lượt bạn! Chọn một bong bóng của bạn", id = "Giliranmu! Pilih satu gelembungmu", tw = "輪到你了！選一個你的泡泡")
    }
    AnimatedContent(text, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() }, label = "turn") {
        Text(
            it, fontSize = 22.sp, fontWeight = FontWeight.Black, lineHeight = 28.sp,
            color = if (g.turn == g.mySide && !g.finished) Ui.primaryDark else Ui.text,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun ResultOverlay(
    g: GameUi, refCode: String?, rewardOffer: Int?, onLobby: () -> Unit, onAgain: () -> Unit,
    /** 🗺️ 모험에서 이겼고 다음 스테이지가 있으면 */
    onNextStage: (() -> Unit)? = null,
) {
    val won = g.winner == g.mySide
    val context = LocalContext.current
    val t = rememberInfiniteTransition(label = "result")
    val jump by t.animateFloat(0f, 1f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "jump")
    Box(
        Modifier.fillMaxSize().background(Color(0x88302040)),
        contentAlignment = Alignment.Center,
    ) {
        // 이기면 내 스킨 테마로 하트 · 달 · 눈송이 · 금가루가 쏟아짐 (모습만)
        // 🏆 승리: 내 캐릭터 승리 효과 + ⏱ 이번 판에 쓴 시계 햄스터 효과 한 겹 (🦴 발자국 · ☁️ 구름 · 🍃 나뭇잎)
        if (won) WinRain(g.mySide, g.mySkin, g.myClock)
        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.padding(32.dp),
        ) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // 🐰 이기면 연승 리본이 바로 하나 늘어나는 모습 (서버가 알려 준 새 연승으로)
                val newRibbons = if (won && g.mySkin == Animal.RABBIT && g.rabbitStreak > 0) g.rabbitStreak else g.myRibbons
                var shownRibbons by remember { mutableStateOf(g.myRibbons) }
                val ribbonPop = remember { Animatable(1f) }
                LaunchedEffect(newRibbons) {
                    if (newRibbons != shownRibbons) {
                        delay(600)
                        shownRibbons = newRibbons
                        ribbonPop.snapTo(1.6f)
                        ribbonPop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = androidx.compose.animation.core.Spring.StiffnessLow))
                    }
                }
                Critter(
                    g.mySide, Modifier.size(120.dp).offset(y = (if (won) -jump * 16 else 0f).dp),
                    happy = won, skin = g.mySkin, ribbons = shownRibbons.coerceIn(0, Shop.RABBIT_MAX_RIBBONS),
                )
                if (g.mySkin == Animal.RABBIT && shownRibbons > 0) {
                    Box(Modifier.scale(ribbonPop.value)) { RibbonBadge(shownRibbons, exact = true) }
                }
                Text(
                    if (won) tr("승리! 🎉", "You win! 🎉", zh = "你赢了！🎉", hi = "आप जीत गए! 🎉", es = "¡Ganaste! 🎉", fr = "Victoire ! 🎉", ar = "لقد فزت! 🎉", de = "Gewonnen! 🎉", pt = "Você venceu! 🎉", ru = "Победа! 🎉", ja = "勝利！🎉", th = "คุณชนะ! 🎉", vi = "Bạn thắng! 🎉", id = "Kamu menang! 🎉", tw = "你贏了！🎉") else tr("아쉬운 패배…", "So close…", zh = "差一点…", hi = "बस थोड़ा सा रह गया…", es = "Casi…", fr = "Presque…", ar = "كدت تفوز…", de = "Knapp daneben…", pt = "Quase…", ru = "Почти…", ja = "惜しい…", th = "เกือบแล้ว…", vi = "Tiếc quá…", id = "Nyaris…", tw = "差一點…"),
                    fontSize = 32.sp, fontWeight = FontWeight.Black,
                    color = if (won) Ui.primaryDark else Ui.text,
                )
                val reason = when (g.reason) {
                    "forfeit" -> if (won) tr("상대가 나갔어요", "Your opponent left", zh = "对手离开了", hi = "विरोधी चला गया", es = "Tu rival se fue", fr = "Ton adversaire est parti", ar = "غادر خصمك", de = "Dein Gegner hat das Spiel verlassen", pt = "Seu rival saiu", ru = "Соперник вышел", ja = "相手が退出しました", th = "คู่แข่งออกไปแล้ว", vi = "Đối thủ đã rời đi", id = "Lawan keluar", tw = "對手離開了") else tr("기권했어요", "You forfeited", zh = "你弃权了", hi = "आपने हार मान ली", es = "Abandonaste", fr = "Tu as abandonné", ar = "لقد انسحبت", de = "Du hast aufgegeben", pt = "Você desistiu", ru = "Вы сдались", ja = "棄権しました", th = "คุณยอมแพ้", vi = "Bạn đã bỏ cuộc", id = "Kamu menyerah", tw = "你棄權了")
                    "timeout" -> if (won) tr("상대가 시간을 넘겼어요", "Your opponent ran out of time", zh = "对手超时了", hi = "विरोधी का समय खत्म हो गया", es = "A tu rival se le acabó el tiempo", fr = "Ton adversaire a dépassé le temps", ar = "انتهى وقت خصمك", de = "Deinem Gegner lief die Zeit ab", pt = "O tempo do rival acabou", ru = "У соперника кончилось время", ja = "相手が時間切れになりました", th = "คู่แข่งหมดเวลา", vi = "Đối thủ hết giờ", id = "Waktu lawan habis", tw = "對手超時了") else tr("시간을 넘겼어요", "You ran out of time", zh = "你超时了", hi = "आपका समय खत्म हो गया", es = "Se te acabó el tiempo", fr = "Tu as dépassé le temps", ar = "انتهى وقتك", de = "Deine Zeit ist abgelaufen", pt = "Seu tempo acabou", ru = "У вас кончилось время", ja = "時間切れになりました", th = "คุณหมดเวลา", vi = "Bạn hết giờ", id = "Waktumu habis", tw = "你超時了")
                    else -> if (won) tr("상대 방울을 모두 터뜨렸어요!", "You popped all their bubbles!", zh = "你戳破了对方所有泡泡！", hi = "आपने उनके सारे बबल फोड़ दिए!", es = "¡Reventaste todas sus burbujas!", fr = "Tu as éclaté toutes ses bulles !", ar = "فجّرت كل فقاعاته!", de = "Du hast alle seine Blasen platzen lassen!", pt = "Você estourou todas as bolhas dele!", ru = "Вы лопнули все его пузыри!", ja = "相手のバブルを全部割りました！", th = "คุณทำฟองเขาแตกหมดแล้ว!", vi = "Bạn đã làm vỡ hết bong bóng của họ!", id = "Kamu memecahkan semua gelembungnya!", tw = "你戳破了對方所有泡泡！") else tr("내 방울이 모두 터졌어요", "All your bubbles popped", zh = "你的泡泡全破了", hi = "आपके सारे बबल फट गए", es = "Todas tus burbujas reventaron", fr = "Toutes tes bulles ont éclaté", ar = "انفجرت كل فقاعاتك", de = "Alle deine Blasen sind geplatzt", pt = "Todas as suas bolhas estouraram", ru = "Все ваши пузыри лопнули", ja = "自分のバブルが全部割れました", th = "ฟองของคุณแตกหมดแล้ว", vi = "Bong bóng của bạn vỡ hết rồi", id = "Semua gelembungmu pecah", tw = "你的泡泡全破了")
                }
                Text(reason, color = Ui.text.copy(alpha = 0.7f))
                if (g.stage != null) {
                    StageResult(g, won)
                    CoinSummary(g.mySkin, g.gameCoins, 0)
                } else if (g.online) {
                    Spacer(Modifier.height(10.dp))
                    val d = g.scoreDelta
                    Text(
                        when {
                            d == null -> tr("점수 계산 중…", "Calculating score…", zh = "正在计算分数…", hi = "स्कोर गिना जा रहा है…", es = "Calculando puntuación…", fr = "Calcul du score…", ar = "جارٍ حساب النقاط…", de = "Punkte werden berechnet…", pt = "Calculando pontuação…", ru = "Подсчёт очков…", ja = "スコア計算中…", th = "กำลังคำนวณคะแนน…", vi = "Đang tính điểm…", id = "Menghitung skor…", tw = "正在計算分數…")
                            d >= 0 -> tr("+$d 점", "+$d pts", zh = "+$d 分", hi = "+$d अंक", es = "+$d pts", fr = "+$d pts", ar = "+$d نقطة", de = "+$d Pkt", pt = "+$d pts", ru = "+$d очк.", ja = "+${d}点", th = "+${d} แต้ม", vi = "+${d} điểm", id = "+${d} poin", tw = "+${d} 分")
                            else -> tr("$d 점", "$d pts", zh = "$d 分", hi = "$d अंक", es = "$d pts", fr = "$d pts", ar = "$d نقطة", de = "$d Pkt", pt = "$d pts", ru = "$d очк.", ja = "${d}点", th = "${d} แต้ม", vi = "${d} điểm", id = "${d} poin", tw = "${d} 分")
                        },
                        fontSize = 26.sp, fontWeight = FontWeight.Black,
                        color = if ((d ?: 0) >= 0) Ui.accent else Ui.danger,
                    )
                    // 😌 매칭 대기 중 판: 지금은 감점 없지만 찾기가 끝나면 다음 판부터 감점
                    if (g.scoredAi && g.noLossPenalty) {
                        Text(tr("😌 사람 찾는 중에 하는 판이라 져도 감점 없어요", "😌 You're still searching for a player, so losing this game costs no points", zh = "😌 正在寻找真人对手，这局输了也不扣分", hi = "😌 खिलाड़ी की खोज जारी है, इसलिए यह गेम हारने पर अंक नहीं कटेंगे", es = "😌 Sigues buscando rival, así que perder esta partida no resta puntos", fr = "😌 La recherche d’un joueur continue : perdre cette partie ne coûte aucun point", ar = "😌 ما زال البحث عن لاعب جاريًا، لذا لن تخسر نقاطًا إذا خسرت هذه المباراة", de = "😌 Die Suche nach einem Spieler läuft noch – eine Niederlage kostet hier keine Punkte", pt = "😌 Ainda procurando um jogador, então perder esta partida não tira pontos", ru = "😌 Поиск игрока продолжается, поэтому за поражение в этой игре очки не снимаются", ja = "😌 人をさがしている間の対戦なので、負けても減点なし", th = "😌 ยังหาผู้เล่นอยู่ แพ้เกมนี้ก็ไม่เสียแต้ม", vi = "😌 Vẫn đang tìm người chơi nên thua trận này không bị trừ điểm", id = "😌 Masih mencari pemain, jadi kalah di laga ini tidak mengurangi poin", tw = "😌 正在尋找真人對手，這局輸了也不扣分"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.accent, textAlign = TextAlign.Center)
                        Text(tr("⏱ 사람 찾기가 끝나면 (10분이 지나거나 멈추면) 다음 판부터는 감점돼요", "⏱ Once the search ends (after 10 min or if you stop it), losses cost points again from the next game", zh = "⏱ 寻找结束后（10 分钟到了或手动停止），从下一局起输了会扣分", hi = "⏱ खोज खत्म होने पर (10 मिनट बाद या रोकने पर) अगले गेम से हार पर अंक कटेंगे", es = "⏱ Cuando termine la búsqueda (a los 10 min o si la detienes), desde la siguiente partida perder resta puntos", fr = "⏱ Une fois la recherche terminée (après 10 min ou si tu l’arrêtes), perdre coûte des points dès la partie suivante", ar = "⏱ عند انتهاء البحث (بعد 10 دقائق أو إذا أوقفته) ستُخصم النقاط عند الخسارة بدءًا من المباراة التالية", de = "⏱ Endet die Suche (nach 10 Min. oder wenn du sie stoppst), kosten Niederlagen ab der nächsten Partie wieder Punkte", pt = "⏱ Quando a busca terminar (após 10 min ou se você parar), perder tira pontos a partir da próxima partida", ru = "⏱ Когда поиск закончится (через 10 мин или если остановить), со следующей игры за поражение снова снимаются очки", ja = "⏱ さがすのが終わったら（10分たつか止めたら）、次の対戦から負けると減点されます", th = "⏱ เมื่อเลิกหา (ครบ 10 นาทีหรือกดหยุด) ตั้งแต่เกมถัดไปแพ้จะเสียแต้ม", vi = "⏱ Khi ngừng tìm (sau 10 phút hoặc khi bạn dừng), từ trận sau thua sẽ bị trừ điểm", id = "⏱ Setelah pencarian selesai (10 menit atau kamu hentikan), mulai laga berikutnya kalah akan mengurangi poin", tw = "⏱ 尋找結束後（10 分鐘到了或手動停止），從下一局起輸了會扣分"), fontSize = 12.sp, color = Ui.text.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                    }
                    if (g.friend && !g.friendRated) {
                        Text(
                            tr("🤝 친선전 (오늘 이 친구와는 점수가 걸린 ${OnlineRepository.FRIEND_RATED_PER_DAY}판을 다 했어요)", "🤝 Friendly match (you've played today's ${OnlineRepository.FRIEND_RATED_PER_DAY} scored games with this friend)",
                                zh = "🤝 友谊赛（今天与这位好友的 ${OnlineRepository.FRIEND_RATED_PER_DAY} 局计分赛已用完）", es = "🤝 Amistoso (ya jugaste las ${OnlineRepository.FRIEND_RATED_PER_DAY} partidas con puntos de hoy con este amigo)",
                                fr = "🤝 Match amical (les ${OnlineRepository.FRIEND_RATED_PER_DAY} parties notées du jour avec cet ami sont jouées)", de = "🤝 Freundschaftsspiel (die ${OnlineRepository.FRIEND_RATED_PER_DAY} gewerteten Partien mit diesem Freund sind heute schon gespielt)",
                                pt = "🤝 Amistoso (as ${OnlineRepository.FRIEND_RATED_PER_DAY} partidas com pontos de hoje com este amigo já foram jogadas)", ru = "🤝 Товарищеский матч (сегодняшние ${OnlineRepository.FRIEND_RATED_PER_DAY} игр на очки с этим другом сыграны)",
                                ja = "🤝 フレンドリーマッチ（今日はこの友だちとの点数付き${OnlineRepository.FRIEND_RATED_PER_DAY}戦を終えました）", th = "🤝 แมตช์มิตรภาพ (วันนี้เล่นนับแต้มกับเพื่อนคนนี้ครบ ${OnlineRepository.FRIEND_RATED_PER_DAY} เกมแล้ว)", vi = "🤝 Trận giao hữu (hôm nay đã đủ ${OnlineRepository.FRIEND_RATED_PER_DAY} trận tính điểm với bạn này)", id = "🤝 Laga persahabatan (sudah ${OnlineRepository.FRIEND_RATED_PER_DAY} laga berpoin dengan teman ini hari ini)", hi = "🤝 दोस्ताना मैच (आज इस दोस्त के साथ ${OnlineRepository.FRIEND_RATED_PER_DAY} अंकों वाले गेम हो चुके)", ar = "🤝 مباراة ودية (لعبت اليوم ${OnlineRepository.FRIEND_RATED_PER_DAY} مباريات بنقاط مع هذا الصديق)", tw = "🤝 友誼賽（今天與這位好友的 ${OnlineRepository.FRIEND_RATED_PER_DAY} 局計分賽已用完）"),
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.75f), textAlign = TextAlign.Center,
                        )
                    }
                    if (g.myBoost && (d ?: 0) > 0) {
                        Text(
                            tr("🚀 ×3 부스터 적용!", "🚀 x3 booster applied!", zh = "🚀 ×3 加成生效！", hi = "🚀 ×3 बूस्टर लगा!",
                                es = "🚀 ¡Potenciador x3 aplicado!", fr = "🚀 Booster x3 appliqué !", ar = "🚀 تم تطبيق المضاعِف ×3!",
                                de = "🚀 x3-Booster angewendet!", pt = "🚀 Impulso x3 aplicado!", ru = "🚀 Бустер x3 сработал!",
                                ja = "🚀 ×3 ブースター適用！", th = "🚀 ใช้บูสเตอร์ x3 แล้ว!", vi = "🚀 Đã áp dụng booster x3!", id = "🚀 Booster x3 dipakai!", tw = "🚀 ×3 加成生效！"),
                            fontSize = 16.sp, fontWeight = FontWeight.Black, color = Ui.primaryDark,
                        )
                    }
                    if (g.scoreBonus > 0) {
                        Text(
                            tr("✨ 계급 보너스 +${g.scoreBonus}점 포함", "✨ Includes rank bonus +${g.scoreBonus}", zh = "✨ 含等级奖励 +${g.scoreBonus}", hi = "✨ रैंक बोनस +${g.scoreBonus} शामिल", es = "✨ Incluye bonus de rango +${g.scoreBonus}", fr = "✨ Bonus de rang inclus +${g.scoreBonus}", ar = "✨ يشمل مكافأة الرتبة +${g.scoreBonus}", de = "✨ Inkl. Rangbonus +${g.scoreBonus}", pt = "✨ Inclui bônus de rank +${g.scoreBonus}", ru = "✨ С бонусом ранга +${g.scoreBonus}", ja = "✨ ランクボーナス +${g.scoreBonus} 込み", th = "✨ รวมโบนัสระดับ +${g.scoreBonus}", vi = "✨ Gồm thưởng hạng +${g.scoreBonus}", id = "✨ Termasuk bonus pangkat +${g.scoreBonus}", tw = "✨ 含等級獎勵 +${g.scoreBonus}"),
                            fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ui.gold.copy(red = 0.85f, green = 0.6f, blue = 0f),
                        )
                    }
                    if (!won && g.myShield) {
                        Text(
                            tr("🛡️ 기사의 방패! 오늘 첫 패배라 점수를 지켰어요", "🛡️ Knight's shield! First loss today — no points lost",
                                zh = "🛡️ 骑士之盾！今天第一次输，分数保住了", es = "🛡️ ¡Escudo de caballero! Primera derrota de hoy: sin perder puntos",
                                fr = "🛡️ Bouclier du chevalier ! 1re défaite du jour : aucun point perdu", de = "🛡️ Ritterschild! Erste Niederlage heute – keine Punkte verloren",
                                pt = "🛡️ Escudo do cavaleiro! 1ª derrota de hoje: sem perder pontos", ru = "🛡️ Щит рыцаря! Первое поражение сегодня — очки сохранены",
                                ja = "🛡️ 騎士の盾！今日最初の負けなので点数を守ったよ", th = "🛡️ โล่อัศวิน! แพ้ครั้งแรกของวันนี้ — ไม่เสียแต้ม", vi = "🛡️ Khiên hiệp sĩ! Thua lần đầu hôm nay — không mất điểm", id = "🛡️ Perisai ksatria! Kalah pertama hari ini — poin aman", hi = "🛡️ नाइट की ढाल! आज की पहली हार — कोई अंक नहीं कटे", ar = "🛡️ درع الفارس! أول خسارة اليوم — لم تخسر نقاطًا", tw = "🛡️ 騎士之盾！今天第一次輸，分數保住了"),
                            fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFF4F6FB8), textAlign = TextAlign.Center,
                        )
                    }
                    if (won && g.rabbitStreak > 0) RabbitResult(g.rabbitStreak, g.rabbitCoins)
                    if (won && g.unicornCoins > 0) UnicornResult(g.unicornCoins)
                    // 📦 보물상자 · 🔮 예언 점수 절반
                    newCharResultLines(g).forEach { line ->
                        Text(line, fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFF6A4FD8), textAlign = TextAlign.Center)
                    }
                    CoinSummary(g.mySkin, g.gameCoins, if (won) g.rabbitCoins + g.unicornCoins + g.treasureCoins + g.santaCoins + g.crownCoins + g.pirateCoins + g.pirateMap else 0)
                    if (rewardOffer != null) {
                        Text(
                            tr(
"📺 로비로 갈 때 광고를 보면 ${rewardOffer}점을 돌려받아요",
"📺 Watch an ad on the way out to get ${rewardOffer} pts back",
zh = "📺 离开时看个广告，可拿回 ${rewardOffer} 分", hi = "📺 बाहर जाते समय विज्ञापन देखें, ${rewardOffer} अंक वापस पाएँ", es = "📺 Mira un anuncio al salir y recupera ${rewardOffer} pts", fr = "📺 Regarde une pub en sortant pour récupérer ${rewardOffer} pts", ar = "📺 شاهد إعلانًا عند الخروج لتستعيد ${rewardOffer} نقطة", de = "📺 Sieh beim Verlassen eine Werbung und hol dir ${rewardOffer} Pkt zurück", pt = "📺 Assista a um anúncio ao sair e recupere ${rewardOffer} pts", ru = "📺 Посмотрите рекламу при выходе и верните ${rewardOffer} очк.", ja = "📺 退出時に広告を見ると ${rewardOffer}点が戻ります", th = "📺 ดูโฆษณาตอนออกเพื่อรับ ${rewardOffer} แต้มคืน", vi = "📺 Xem quảng cáo khi rời để lấy lại ${rewardOffer} điểm", id = "📺 Tonton iklan saat keluar untuk dapat ${rewardOffer} poin kembali", tw = "📺 離開時看個廣告，可拿回 ${rewardOffer} 分",
),
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.accent,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                // 📣 이겼으면 승리 카드 공유 (내 추천 코드 링크 포함 → 친구가 들어오면 둘 다 +30점)
                if (won) {
                    Button(
                        onClick = { ShareCard.share(context, winCard(g, refCode)); com.bubble.game.analytics.Track.share("win_card") },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        Text(tr("📣 자랑하기", "📣 Share my win", zh = "📣 炫耀一下", hi = "📣 जीत शेयर करें", es = "📣 Presumir", fr = "📣 Partager ma victoire", ar = "📣 شارك فوزك", de = "📣 Sieg teilen", pt = "📣 Compartilhar vitória", ru = "📣 Похвастаться", ja = "📣 自慢する", th = "📣 อวดชัยชนะ", vi = "📣 Khoe chiến thắng", id = "📣 Pamerkan kemenangan", tw = "📣 炫耀一下"), fontWeight = FontWeight.Black)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (g.stage != null) {
                        // 🗺️ 모험: 이겼으면 다음 이야기(마지막이면 다시 하기), 졌으면 다시 도전
                        OutlinedButton(onClick = onNextStage ?: onAgain, shape = RoundedCornerShape(18.dp)) {
                            Text(
                                if (onNextStage != null) StageText.next else if (won) StageText.again else StageText.retry,
                                color = Ui.accent, fontWeight = FontWeight.Bold,
                            )
                        }
                    } else if (g.aiLevel != null) {
                        OutlinedButton(onClick = onAgain, shape = RoundedCornerShape(18.dp)) { Text(tr("한 판 더", "Play again", zh = "再来一局", hi = "फिर से खेलें", es = "Jugar de nuevo", fr = "Rejouer", ar = "العب مجددًا", de = "Nochmal spielen", pt = "Jogar de novo", ru = "Ещё раз", ja = "もう一回", th = "เล่นอีกตา", vi = "Chơi lại", id = "Main lagi", tw = "再來一局")) }
                    }
                    Button(
                        onClick = onLobby, shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                    ) { Text(tr("로비로", "Lobby", zh = "大厅", hi = "लॉबी", es = "Sala", fr = "Accueil", ar = "الردهة", de = "Lobby", pt = "Lobby", ru = "Лобби", ja = "ロビー", th = "ล็อบบี้", vi = "Sảnh", id = "Lobi", tw = "大廳")) }
                }
            }
        }
    }
}

/** 친구 대전에서 한 사람이 끝내 안 들어와 승패 없이 취소된 판 */
@Composable
private fun AbortOverlay(onLobby: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x88302040)), contentAlignment = Alignment.Center) {
        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.padding(32.dp),
        ) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    tr("대전 취소", "Battle cancelled", zh = "对战已取消", es = "Batalla cancelada", fr = "Duel annulé", de = "Duell abgebrochen", pt = "Batalha cancelada", ru = "Бой отменён", ja = "対戦キャンセル", th = "ยกเลิกการแข่ง", vi = "Đã hủy trận", id = "Laga dibatalkan", hi = "मुकाबला रद्द", ar = "أُلغيت المباراة", tw = "對戰已取消"),
                    fontSize = 28.sp, fontWeight = FontWeight.Black, color = Ui.text,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("상대가 들어오지 않아 대전을 취소했어요. 점수는 그대로예요", "Your opponent never joined, so the battle was cancelled. No points changed",
                        zh = "对手没有进入，对战已取消，分数不变", es = "Tu rival no entró, así que se canceló. Sin cambios de puntos",
                        fr = "Ton adversaire n’est pas venu, le duel est annulé. Aucun point changé", de = "Dein Gegner kam nicht, das Duell wurde abgebrochen. Keine Punkte verändert",
                        pt = "Seu rival não entrou, a batalha foi cancelada. Pontos sem mudança", ru = "Соперник не зашёл, бой отменён. Очки не изменились",
                        ja = "相手が入ってこなかったので対戦をキャンセルしました。点数は変わりません", th = "คู่แข่งไม่เข้ามา การแข่งจึงถูกยกเลิก แต้มไม่เปลี่ยน", vi = "Đối thủ không vào nên trận bị hủy. Điểm không đổi", id = "Lawan tidak masuk, jadi laga dibatalkan. Poin tidak berubah", hi = "विरोधी कभी नहीं आया, इसलिए मुकाबला रद्द हुआ। अंक नहीं बदले", ar = "لم ينضم خصمك أبدًا، لذا أُلغيت المباراة. لم تتغير النقاط", tw = "對手沒有進入，對戰已取消，分數不變"),
                    color = Ui.text.copy(alpha = 0.7f), textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onLobby, shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                ) { Text(tr("로비로", "Lobby", zh = "大厅", hi = "लॉबी", es = "Sala", fr = "Accueil", ar = "الردهة", de = "Lobby", pt = "Lobby", ru = "Лобби", ja = "ロビー", th = "ล็อบบี้", vi = "Sảnh", id = "Lobi", tw = "大廳")) }
            }
        }
    }
}

/** 승리 공유 카드 내용 (화면 언어로) */
private fun winCard(g: GameUi, refCode: String?): ShareCard.Win {
    val d = g.scoreDelta
    val after = (g.myScore ?: 0) + (d ?: 0)
    val rank = Tier.of(after)
    val pts = when {
        d == null || !g.online -> ""
        d > 0 -> tr("+${d}점 · ", "+$d pts · ", zh = "+$d 分 · ", ja = "+${d}点 · ", th = "+${d} แต้ม · ", vi = "+${d} điểm · ", id = "+${d} poin · ", hi = "+${d} अंक · ", ar = "+${d} نقطة · ", es = "+${d} pts · ", fr = "+${d} pts · ", de = "+${d} Pkt · ", pt = "+${d} pts · ", ru = "+${d} очк. · ", tw = "+${d} 分 · ")
        else -> ""
    }
    val vs = when {
        g.friend -> tr("👫 친구 대전", "👫 Friend battle", zh = "👫 好友对战", es = "👫 Duelo entre amigos", fr = "👫 Duel entre amis", de = "👫 Freundesduell", pt = "👫 Duelo entre amigos", ru = "👫 Бой с другом", ja = "👫 友だち対戦", th = "👫 แข่งกับเพื่อน", vi = "👫 Đấu bạn bè", id = "👫 Tanding teman", hi = "👫 दोस्त से मुकाबला", ar = "👫 مباراة صديق", tw = "👫 好友對戰")
        g.aiLevel != null -> tr("🤖 AI 대전", "🤖 AI battle", zh = "🤖 AI 对战", es = "🤖 Batalla IA", fr = "🤖 Combat IA", de = "🤖 KI-Duell", pt = "🤖 Batalha IA", ru = "🤖 Бой с ИИ", ja = "🤖 AI対戦", th = "🤖 แข่งกับ AI", vi = "🤖 Đấu AI", id = "🤖 Laga AI", hi = "🤖 AI मुकाबला", ar = "🤖 مباراة الذكاء الاصطناعي", tw = "🤖 AI 對戰")
        else -> tr("🎲 랜덤 매칭", "🎲 Random match", zh = "🎲 随机匹配", es = "🎲 Partida aleatoria", fr = "🎲 Match aléatoire", de = "🎲 Zufallsmatch", pt = "🎲 Partida aleatória", ru = "🎲 Случайный матч", ja = "🎲 ランダムマッチ", th = "🎲 จับคู่สุ่ม", vi = "🎲 Ghép ngẫu nhiên", id = "🎲 Laga acak", hi = "🎲 रैंडम मैच", ar = "🎲 مباراة عشوائية", tw = "🎲 隨機配對")
    }
    val link = refCode?.let { Invite.link(it) } ?: Invite.PAGE
    val footer = if (refCode != null) {
        tr("추천 코드 $refCode · 둘 다 +30점 🎁", "Code $refCode · we both get +30 🎁", zh = "邀请码 $refCode · 双方各 +30 🎁", es = "Código $refCode · ambos +30 🎁", fr = "Code $refCode · +30 pour nous deux 🎁", de = "Code $refCode · beide +30 🎁", pt = "Código $refCode · os dois +30 🎁", ru = "Код $refCode · обоим +30 🎁", ja = "招待コード $refCode · 2人とも+30 🎁", th = "รหัส ${refCode} · ได้ +30 ทั้งคู่ 🎁", vi = "Mã ${refCode} · cả hai được +30 🎁", id = "Kode ${refCode} · kita sama-sama +30 🎁", hi = "कोड ${refCode} · हम दोनों को +30 🎁", ar = "الرمز ${refCode} · كلانا يحصل على +30 🎁", tw = "邀請碼 ${refCode} · 雙方各 +30 🎁")
    } else {
        tr("고양이 vs 햄스터 1:1 방울 대결", "Cats vs Hamsters 1:1 bubble battle", zh = "猫咪 vs 仓鼠 1:1 泡泡对决", es = "Gatos vs Hámsteres 1:1", fr = "Chats contre Hamsters 1:1", de = "Katzen gegen Hamster 1:1", pt = "Gatos vs Hamsters 1:1", ru = "Котики против хомяков 1:1", ja = "ネコ vs ハムスター 1対1", th = "ศึกฟองสบู่ 1:1 แมว vs แฮมสเตอร์", vi = "Đại chiến bong bóng 1:1 Mèo vs Hamster", id = "Duel gelembung 1:1 Kucing vs Hamster", hi = "बिल्ली बनाम हैम्स्टर 1:1 बबल बैटल", ar = "القطط ضد الهامستر: معركة فقاعات 1:1", tw = "貓咪 vs 倉鼠 1:1 泡泡對決")
    }
    val message = tr(
        "Bubble 냥햄대전에서 ${g.opponentName}을(를) 이겼어! 🏆 너도 한 판 해볼래?" + (refCode?.let { "\n내 추천 코드 $it 넣으면 우리 둘 다 +30점 🎁" } ?: "") + "\n$link",
        "I beat ${g.opponentName} in Bubble: Cats vs Hamsters! 🏆 Wanna try?" + (refCode?.let { "\nUse my code $it and we both get +30 pts 🎁" } ?: "") + "\n$link",
        zh = "我在 Bubble 猫咪大战仓鼠里赢了 ${g.opponentName}！🏆 你也来一局？" + (refCode?.let { "\n输入我的邀请码 $it，我们各得 +30 分 🎁" } ?: "") + "\n$link",
        tw = "我在 Bubble 貓咪大戰倉鼠裡贏了 ${g.opponentName}！🏆 你也來一局？" + (refCode?.let { "\n輸入我的邀請碼 $it，我們各得 +30 分 🎁" } ?: "") + "\n$link",
        hi = "मैंने Bubble: बिल्ली बनाम हैम्स्टर में ${g.opponentName} को हराया! 🏆 तुम भी आज़माओगे?" + (refCode?.let { "\nमेरा कोड $it डालो, हम दोनों को +30 अंक 🎁" } ?: "") + "\n$link",
        es = "¡Le gané a ${g.opponentName} en Bubble! 🏆 ¿Te animas?" + (refCode?.let { "\nUsa mi código $it y ambos ganamos +30 pts 🎁" } ?: "") + "\n$link",
        fr = "J’ai battu ${g.opponentName} dans Bubble ! 🏆 Tu tentes ?" + (refCode?.let { "\nAvec mon code $it, on gagne +30 pts chacun 🎁" } ?: "") + "\n$link",
        ar = "هزمت ${g.opponentName} في Bubble: القطط ضد الهامستر! 🏆 تريد أن تجرّب؟" + (refCode?.let { "\nاستخدم رمزي $it ونحصل كلانا على +30 نقطة 🎁" } ?: "") + "\n$link",
        de = "Ich habe ${g.opponentName} in Bubble besiegt! 🏆 Probierst du’s?" + (refCode?.let { "\nMit meinem Code $it bekommen wir beide +30 Pkt 🎁" } ?: "") + "\n$link",
        pt = "Venci ${g.opponentName} no Bubble! 🏆 Bora jogar?" + (refCode?.let { "\nUse meu código $it e nós dois ganhamos +30 pts 🎁" } ?: "") + "\n$link",
        ru = "Я победил ${g.opponentName} в Bubble! 🏆 Сыграешь?" + (refCode?.let { "\nВведи мой код $it — получим по +30 очк. 🎁" } ?: "") + "\n$link",
        ja = "Bubble で ${g.opponentName} に勝ったよ！🏆 一緒にやろう？" + (refCode?.let { "\n招待コード $it を入れると2人とも +30点 🎁" } ?: "") + "\n$link",
        th = "ฉันชนะ ${g.opponentName} ใน Bubble: แมว vs แฮมสเตอร์! 🏆 ลองเล่นไหม?" + (refCode?.let { "\nใช้รหัสของฉัน $it แล้วเราได้ +30 แต้มทั้งคู่ 🎁" } ?: "") + "\n$link",
        vi = "Mình đã thắng ${g.opponentName} trong Bubble: Mèo vs Hamster! 🏆 Thử không?" + (refCode?.let { "\nDùng mã $it của mình, cả hai được +30 điểm 🎁" } ?: "") + "\n$link",
        id = "Aku mengalahkan ${g.opponentName} di Bubble: Kucing vs Hamster! 🏆 Mau coba?" + (refCode?.let { "\nPakai kodeku $it, kita sama-sama dapat +30 poin 🎁" } ?: "") + "\n$link",
    )
    return ShareCard.Win(
        title = tr("승리!", "Victory!", zh = "胜利！", hi = "जीत!", es = "¡Victoria!", fr = "Victoire !", ar = "فوز!", de = "Sieg!", pt = "Vitória!", ru = "Победа!", ja = "勝利！", th = "ชนะ!", vi = "Chiến thắng!", id = "Menang!", tw = "勝利！"),
        matchLine = "$vs · ${g.myName} vs ${g.opponentName}",
        scoreLine = pts + "${rank.emoji} ${rank.label}",
        emoji = "🐹",
        footer = footer,
        message = message,
    )
}

/** 남은 분할 횟수. 줄어들면 "-1"이 떠오르며 사라집니다. */
@Composable
/** [compact]: 옆에 💖 · 🚀 · 🎀가 같이 붙어 줄이 좁을 때는 "1/3" 글자를 빼고 점(●●○)만 (이름표가 "Sl…"로 줄어들지 않게) */
private fun SplitCounter(left: Int, compact: Boolean = false) {
    var previous by remember { mutableStateOf(left) }
    val drop = remember { Animatable(1f) }
    val bump = remember { Animatable(1f) }
    var lost by remember { mutableStateOf(0) }
    LaunchedEffect(left) {
        if (left < previous) {
            lost = previous - left
            launch {
                bump.snapTo(1.35f)
                bump.animateTo(1f, spring(dampingRatio = 0.35f))
            }
            drop.snapTo(0f)
            drop.animateTo(1f, tween(1_400))
        }
        previous = left
    }
    Box(contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .scale(bump.value)
                .background(
                    if (left == 0) Color(0xFFE0E0E0) else Ui.accent.copy(alpha = 0.18f),
                    RoundedCornerShape(50),
                )
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("✂️", fontSize = 14.sp)
            Spacer(Modifier.width(if (compact) 2.dp else 4.dp))
            repeat(GameLogic.MAX_SPLITS) { i ->
                Box(
                    Modifier
                        .padding(horizontal = 1.5.dp)
                        .size(9.dp)
                        .background(if (i < left) Ui.accent else Color(0xFFBDBDBD), RoundedCornerShape(50)),
                )
            }
            if (!compact) {
            Spacer(Modifier.width(5.dp))
            Text(
                "$left/${GameLogic.MAX_SPLITS}",
                maxLines = 1, softWrap = false,
                fontWeight = FontWeight.Black, fontSize = 14.sp,
                color = if (left == 0) Color(0xFF9E9E9E) else Ui.accent,
            )
            }
        }
        if (drop.value < 1f) {
            Text(
                "-$lost",
                fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ui.danger,
                modifier = Modifier
                    .offset(y = (-18 - drop.value * 26).dp)
                    .scale(1f + (1f - drop.value) * 0.4f)
                    .alpha(1f - drop.value),
            )
        }
    }
}

/**
 * 보상형 전면 광고 안내 화면 (AdMob 정책: 광고 전에 보상 내용을 알리고 건너뛸 수 있어야 함).
 * 5초 뒤 자동으로 광고가 시작되며, 언제든 건너뛸 수 있습니다.
 */
@Composable
private fun RewardIntro(points: Int, onSkip: () -> Unit, onWatch: () -> Unit) {
    var remain by remember { mutableStateOf(5) }
    LaunchedEffect(Unit) {
        while (remain > 0) {
            delay(1_000)
            remain--
        }
        onWatch()
    }
    BackHandler(onBack = onSkip)
    Box(
        Modifier.fillMaxSize().background(Color(0xCC201530)),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.padding(28.dp),
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📺", fontSize = 44.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    tr(
"광고를 보면\n잃은 점수 중 ${points}점을 돌려드려요",
"Watch an ad to get\n${points} of your lost points back",
zh = "看广告可拿回\n你损失的 ${points} 分", hi = "विज्ञापन देखें और\nखोए हुए ${points} अंक वापस पाएँ", es = "Mira un anuncio y recupera\n${points} de los puntos perdidos", fr = "Regarde une pub pour récupérer\n${points} de tes points perdus", ar = "شاهد إعلانًا لتستعيد\n${points} من نقاطك المفقودة", de = "Sieh eine Werbung und hol dir\n${points} verlorene Punkte zurück", pt = "Assista a um anúncio e recupere\n${points} dos pontos perdidos", ru = "Посмотрите рекламу и верните\n${points} потерянных очков", ja = "広告を見ると\n失った点数のうち${points}点が戻ります", th = "ดูโฆษณาเพื่อรับ\nแต้มที่เสียไป ${points} คืน", vi = "Xem quảng cáo để lấy lại\n${points} điểm đã mất", id = "Tonton iklan untuk dapat\n${points} poin yang hilang kembali", tw = "看廣告可拿回\n你損失的 ${points} 分",
),
                    fontSize = 20.sp, fontWeight = FontWeight.Black, color = Ui.text,
                    textAlign = TextAlign.Center, lineHeight = 28.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("${remain}초 후 광고가 시작돼요", "Ad starts in ${remain}s", zh = "广告将在 ${remain} 秒后开始", hi = "विज्ञापन ${remain} सेकंड में शुरू होगा", es = "El anuncio empieza en ${remain} s", fr = "La pub commence dans ${remain} s", ar = "يبدأ الإعلان خلال ${remain} ث", de = "Werbung startet in ${remain} s", pt = "O anúncio começa em ${remain} s", ru = "Реклама через ${remain} с", ja = "${remain}秒後に広告が始まります", th = "โฆษณาจะเริ่มใน ${remain} วิ", vi = "Quảng cáo bắt đầu sau ${remain}s", id = "Iklan mulai dalam ${remain} dtk", tw = "廣告將在 ${remain} 秒後開始"),
                    fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ui.accent,
                )
                Text(
                    tr("광고를 끝까지 봐야 점수가 돌아와요", "Watch to the end to get your points back", zh = "看完整个广告才能拿回分数", hi = "अंक वापस पाने के लिए पूरा विज्ञापन देखें", es = "Míralo hasta el final para recuperar tus puntos", fr = "Regarde jusqu’au bout pour récupérer tes points", ar = "شاهده حتى النهاية لتستعيد نقاطك", de = "Bis zum Ende ansehen, um die Punkte zu bekommen", pt = "Assista até o fim para recuperar seus pontos", ru = "Досмотрите до конца, чтобы вернуть очки", ja = "最後まで見ると点数が戻ります", th = "ดูจนจบเพื่อรับแต้มคืน", vi = "Xem đến hết để lấy lại điểm", id = "Tonton sampai habis untuk dapat poin kembali", tw = "看完整個廣告才能拿回分數"),
                    fontSize = 12.sp, color = Ui.text.copy(alpha = 0.6f),
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onSkip, shape = RoundedCornerShape(18.dp)) {
                        Text(tr("괜찮아요 (건너뛰기)", "No thanks (skip)", zh = "不用了（跳过）", hi = "नहीं, धन्यवाद (छोड़ें)", es = "No, gracias (saltar)", fr = "Non merci (passer)", ar = "لا، شكرًا (تخطٍّ)", de = "Nein danke (überspringen)", pt = "Não, obrigado (pular)", ru = "Нет, спасибо (пропустить)", ja = "いいえ（スキップ）", th = "ไม่เป็นไร (ข้าม)", vi = "Thôi (bỏ qua)", id = "Tidak usah (lewati)", tw = "不用了（跳過）"), color = Ui.text)
                    }
                    Button(
                        onClick = onWatch, shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                    ) { Text(tr("지금 보기", "Watch now", zh = "现在观看", hi = "अभी देखें", es = "Ver ahora", fr = "Regarder", ar = "شاهد الآن", de = "Jetzt ansehen", pt = "Assistir agora", ru = "Смотреть", ja = "今すぐ見る", th = "ดูเลย", vi = "Xem ngay", id = "Tonton", tw = "現在觀看"), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

// ======================= 상점 =======================

/** 상점 안내: 아이템이 어떤 대전에서 효과가 있는지 한눈에 */
@Composable
private fun ItemUsageCard() {
    val yes = Color(0xFF2E9E5B)
    val no = Ui.text.copy(alpha = 0.35f)
    @Composable
    fun Cell(text: String, color: Color, bg: Color, modifier: Modifier) {
        Box(modifier.padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
            Text(
                text, color = color, fontWeight = FontWeight.Black, fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().background(bg, RoundedCornerShape(10.dp)).padding(vertical = 6.dp),
            )
        }
    }
    val on = tr("✓ 효과", "✓ Works", zh = "✓ 有效", hi = "✓ असर", es = "✓ Sí", fr = "✓ Oui", ar = "✓ يعمل", de = "✓ Ja", pt = "✓ Sim", ru = "✓ Да", ja = "✓ 効果", th = "✓ มีผล", vi = "✓ Có hiệu lực", id = "✓ Berlaku", tw = "✓ 有效")
    val off = tr("— 없음", "— None", zh = "— 无", hi = "— नहीं", es = "— No", fr = "— Non", ar = "— لا", de = "— Nein", pt = "— Não", ru = "— Нет", ja = "— なし", th = "— ไม่มี", vi = "— Không", id = "— Tidak", tw = "— 無")
    val look = tr("👀 모습만", "👀 Look only", zh = "👀 仅外观", hi = "👀 सिर्फ़ रूप", es = "👀 Solo look", fr = "👀 Look seul", ar = "👀 الشكل فقط", de = "👀 Nur Look", pt = "👀 Só visual", ru = "👀 Только вид", ja = "👀 見た目だけ", th = "👀 แค่หน้าตา", vi = "👀 Chỉ ngoại hình", id = "👀 Tampilan saja", tw = "👀 僅外觀")
    val rows = listOf(
        tr("💖 부활물약", "💖 Potion", zh = "💖 药水", hi = "💖 पोशन", es = "💖 Poción", fr = "💖 Potion", ar = "💖 جرعة", de = "💖 Trank", pt = "💖 Poção", ru = "💖 Зелье", ja = "💖 復活薬", th = "💖 ยา", vi = "💖 Thuốc", id = "💖 Ramuan", tw = "💖 藥水") to listOf(true, true, true),
        WrapText.title to listOf(true, true, true),
        tr("🚀 ×3 부스터", "🚀 x3 Booster", zh = "🚀 ×3 加成", hi = "🚀 ×3 बूस्टर", es = "🚀 x3", fr = "🚀 Booster x3", ar = "🚀 ×3", de = "🚀 x3-Booster", pt = "🚀 x3", ru = "🚀 Бустер x3", ja = "🚀 ×3", th = "🚀 บูสเตอร์ x3", vi = "🚀 Booster x3", id = "🚀 Booster x3", tw = "🚀 ×3 加成") to listOf(true, false, false),
        tr("🐾 동물 친구", "🐾 Animals", zh = "🐾 动物", hi = "🐾 जानवर", es = "🐾 Animales", fr = "🐾 Animaux", ar = "🐾 حيوانات", de = "🐾 Tiere", pt = "🐾 Animais", ru = "🐾 Зверята", ja = "🐾 どうぶつ", th = "🐾 สัตว์", vi = "🐾 Thú", id = "🐾 Hewan", tw = "🐾 動物") to listOf(true, null, false),
    )
    SoftCard {
        Text(
            tr("✨ 아이템은 어디서 효과가 있나요?", "✨ Where do items work?", zh = "✨ 道具在哪里有效？", hi = "✨ आइटम कहाँ काम करते हैं?", es = "✨ ¿Dónde funcionan los objetos?", fr = "✨ Où marchent les objets ?", ar = "✨ أين تعمل العناصر؟", de = "✨ Wo wirken Items?", pt = "✨ Onde os itens funcionam?", ru = "✨ Где работают предметы?", ja = "✨ アイテムはどこで効く？", th = "✨ ไอเทมใช้ได้ที่ไหน?", vi = "✨ Vật phẩm dùng ở đâu?", id = "✨ Item berlaku di mana?", tw = "✨ 道具在哪裡有效？"),
            fontWeight = FontWeight.Black, color = Ui.text, fontSize = 16.sp,
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1.3f))
            listOf(
                tr("🎲 랜덤", "🎲 Random", zh = "🎲 随机", hi = "🎲 रैंडम", es = "🎲 Aleatoria", fr = "🎲 Aléatoire", ar = "🎲 عشوائي", de = "🎲 Zufall", pt = "🎲 Aleatória", ru = "🎲 Случайный", ja = "🎲 ランダム", th = "🎲 สุ่ม", vi = "🎲 Ngẫu nhiên", id = "🎲 Acak", tw = "🎲 隨機"),
                tr("🤖 AI", "🤖 AI", zh = "🤖 AI", es = "🤖 IA", fr = "🤖 IA", ar = "🤖 AI", de = "🤖 KI", pt = "🤖 IA", ru = "🤖 ИИ", ja = "🤖 AI", th = "🤖 AI", vi = "🤖 AI", id = "🤖 AI", hi = "🤖 AI", tw = "🤖 AI"),
                tr("👫 친구", "👫 Friend", zh = "👫 好友", hi = "👫 दोस्त", es = "👫 Amigo", fr = "👫 Ami", ar = "👫 صديق", de = "👫 Freund", pt = "👫 Amigo", ru = "👫 Друг", ja = "👫 友だち", th = "👫 เพื่อน", vi = "👫 Bạn bè", id = "👫 Teman", tw = "👫 好友"),
            ).forEach { h ->
                Text(h, Modifier.weight(1f), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.75f), textAlign = TextAlign.Center, maxLines = 1)
            }
        }
        rows.forEach { (label, cols) ->
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1.3f), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.text, maxLines = 1)
                cols.forEach { c ->
                    when (c) {
                        true -> Cell(on, yes, yes.copy(alpha = 0.13f), Modifier.weight(1f))
                        false -> Cell(off, no, Ui.text.copy(alpha = 0.06f), Modifier.weight(1f))
                        null -> Cell(look, Ui.accent, Ui.accent.copy(alpha = 0.12f), Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            tr(
                "🤖 AI 대전과 👫 친구 대전에서는 부스터와 동물이 쓰이지 않아요. 개수도 줄지 않으니 안심하세요!",
                "🤖 AI and 👫 friend battles don't use boosters or animals, so you won't lose any!",
                zh = "🤖 AI 对战和 👫 好友对战不会使用加成和动物，数量也不会减少，放心吧！",
                hi = "🤖 AI और 👫 दोस्त मुकाबलों में बूस्टर और जानवर इस्तेमाल नहीं होते, इसलिए घटते भी नहीं!",
                es = "🤖 En batallas contra la IA y 👫 entre amigos no se usan potenciadores ni animales, ¡no pierdes ninguno!",
                fr = "🤖 Les combats contre l’IA et 👫 entre amis n’utilisent ni boosters ni animaux : tu n’en perds aucun !",
                ar = "🤖 معارك الذكاء الاصطناعي و👫 الأصدقاء لا تستخدم المضاعِف ولا الحيوانات، فلن تخسر شيئًا!",
                de = "🤖 KI- und 👫 Freundesduelle verbrauchen keine Booster oder Tiere – du verlierst also nichts!",
                pt = "🤖 Batalhas contra a IA e 👫 entre amigos não usam impulsos nem animais, então você não perde nenhum!",
                ru = "🤖 В боях с ИИ и 👫 с друзьями бустеры и зверята не тратятся — ничего не потеряете!",
                ja = "🤖 AI対戦と 👫 友だち対戦ではブースターとどうぶつは使われません。数も減らないので安心！", th = "🤖 แข่ง AI และ 👫 แข่งกับเพื่อนไม่ใช้บูสเตอร์หรือสัตว์ เลยไม่เสียอะไร!", vi = "🤖 Đấu AI và 👫 đấu bạn bè không dùng booster hay thú, nên bạn không mất gì!", id = "🤖 Laga AI dan 👫 tanding teman tidak memakai booster atau hewan, jadi tak ada yang hilang!", tw = "🤖 AI 對戰和 👫 好友對戰不會使用加成和動物，數量也不會減少，放心吧！",
            ),
            fontSize = 12.sp, color = Ui.text.copy(alpha = 0.75f), lineHeight = 17.sp,
        )
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun ShopScreen(vm: AppViewModel) {
    val ui by vm.lobby.collectAsState()
    val p = ui.profile
    BackHandler(onBack = vm::closeShop)
    var confirm by remember { mutableStateOf<Purchase?>(null) }
    // 👯 쌍둥이 효과 고르기 창
    var twinPicker by remember { mutableStateOf(false) }
    // 🗂 탭: 0 💰 포인트 충전 · 1 🧪 아이템(소모품) · 2 ✨ 스킨 (상점에 들어오면 스킨부터)
    // 🗂 탭: 0 💰 포인트 충전 · 1 🧪 아이템(소모품) · 2 ✨ 스킨 (튜토리얼 상점 안내로 들어오면 스킨부터)
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(2) }
    // ✨ 스킨 칸을 누르면 뜨는 자세한 설명 창
    var detail by remember { mutableStateOf<Animal?>(null) }
    val now = saleClock()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = vm::closeShop) { Text(tr("← 로비", "← Lobby", zh = "← 大厅", hi = "← लॉबी", es = "← Sala", fr = "← Accueil", ar = "→ الردهة", de = "← Lobby", pt = "← Lobby", ru = "← Лобби", ja = "← ロビー", th = "← ล็อบบี้", vi = "← Sảnh", id = "← Lobi", tw = "← 大廳"), color = Ui.text) }
            // 좁은 화면 · 긴 언어: "내 점수" 글이 먼저 줄어들고 숫자(점수 · 💰)는 줄바꿈 없이 그대로
            if (p != null) {
                // 상점에서도 내 점수(계급·랭킹 점수)를 보여 줌: 상점 포인트가 모자라면 여기서 빠짐
                Text(tr("내 점수 ", "My score ", zh = "我的分数 ", hi = "मेरा स्कोर ", es = "Mi puntuación ", fr = "Mon score ", ar = "نقاطي ", de = "Mein Punktestand ", pt = "Minha pontuação ", ru = "Мои очки ", ja = "マイスコア ", th = "คะแนนของฉัน ", vi = "Điểm của tôi ", id = "Skorku ", tw = "我的分數 "), color = Ui.text, fontSize = 14.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                Text(tr("${p.score}점", "${p.score} pts", zh = "${p.score} 分", hi = "${p.score} अंक", es = "${p.score} pts", fr = "${p.score} pts", ar = "${p.score} نقطة", de = "${p.score} Pkt", pt = "${p.score} pts", ru = "${p.score} очк.", ja = "${p.score}点", th = "${p.score} แต้ม", vi = "${p.score} điểm", id = "${p.score} poin", tw = "${p.score} 分"), color = Ui.primaryDark, fontWeight = FontWeight.Black, fontSize = 20.sp, softWrap = false)
                Text("  💰 ${p.coins}", color = Color(0xFFC88A00), fontWeight = FontWeight.Black, fontSize = 18.sp, softWrap = false)
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
        Text(tr("🛒 상점", "🛒 Shop", zh = "🛒 商店", hi = "🛒 दुकान", es = "🛒 Tienda", fr = "🛒 Boutique", ar = "🛒 المتجر", de = "🛒 Shop", pt = "🛒 Loja", ru = "🛒 Магазин", ja = "🛒 ショップ", th = "🛒 ร้านค้า", vi = "🛒 Cửa hàng", id = "🛒 Toko", tw = "🛒 商店"), fontSize = 34.sp, fontWeight = FontWeight.Black, color = Ui.primaryDark)
        Text(tr("💰 상점 포인트를 먼저 쓰고, 모자라면 랭킹 점수에서 빠져요", "💰 Shop points are spent first, then your rank score", zh = "先使用 💰 商店积分，不够时从排行榜分数中扣除", hi = "पहले 💰 शॉप पॉइंट खर्च होंगे, फिर रैंक स्कोर से कटेगा", es = "Primero se gastan los 💰 puntos de tienda y luego tu puntuación de rango", fr = "Les 💰 points boutique sont utilisés d’abord, puis ton score de rang", ar = "تُستخدم 💰 نقاط المتجر أولًا ثم تُخصم من نقاط رتبتك", de = "Zuerst werden 💰 Shop-Punkte verwendet, dann deine Rangpunkte", pt = "Primeiro são usados os 💰 pontos da loja, depois sua pontuação de ranking", ru = "Сначала тратятся 💰 очки магазина, потом рейтинговые очки", ja = "💰 ショップポイントから先に使い、足りない分はランキングスコアから引かれます", th = "💰 ใช้แต้มร้านค้าก่อน แล้วค่อยหักจากคะแนนแรงก์", vi = "💰 Dùng điểm cửa hàng trước, rồi trừ vào điểm hạng", id = "💰 Poin toko dipakai dulu, lalu dipotong dari skor peringkat", tw = "先使用 💰 商店積分，不夠時從排行榜分數中扣除"), fontSize = 12.sp, color = Ui.text.copy(alpha = 0.7f), textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        ui.info?.let { Text(it, color = Ui.accent, fontWeight = FontWeight.Bold) }
        ui.error?.let { Text(it, color = Ui.danger, fontWeight = FontWeight.Bold) }
        if (p == null) return@Column
        // 🎓 튜토리얼에서 들어왔으면 캐릭터 안내
        if (ui.shopTour) ShopTourCard(onDismiss = vm::dismissShopTour)
        Spacer(Modifier.height(6.dp))
        ShopTabs(tab, listOf(tr("💰 포인트", "💰 Points", zh = "💰 积分", hi = "💰 पॉइंट", es = "💰 Puntos", fr = "💰 Points", ar = "💰 النقاط", de = "💰 Punkte", pt = "💰 Pontos", ru = "💰 Очки", ja = "💰 ポイント", th = "💰 แต้ม", vi = "💰 Điểm", id = "💰 Poin", tw = "💰 積分"), tr("🧪 아이템", "🧪 Items", zh = "🧪 道具", hi = "🧪 आइटम", es = "🧪 Objetos", fr = "🧪 Objets", ar = "🧪 العناصر", de = "🧪 Items", pt = "🧪 Itens", ru = "🧪 Предметы", ja = "🧪 アイテム", th = "🧪 ไอเทม", vi = "🧪 Vật phẩm", id = "🧪 Item", tw = "🧪 道具"), tr("✨ 스킨", "✨ Skins", zh = "✨ 皮肤", hi = "✨ स्किन", es = "✨ Aspectos", fr = "✨ Skins", ar = "✨ المظاهر", de = "✨ Skins", pt = "✨ Skins", ru = "✨ Скины", ja = "✨ スキン", th = "✨ สกิน", vi = "✨ Trang phục", id = "✨ Skin", tw = "✨ 造型"))) { tab = it }
        Spacer(Modifier.height(8.dp))
        // 탭마다 따로 스크롤 (탭을 바꾸면 맨 위부터)
        androidx.compose.runtime.key(tab) {
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (tab) {
                0 -> {
                    // 포인트 충전·광고 제거: 구글 플레이 빌드는 Play 결제, 원스토어 빌드는 원스토어 결제
                    PointsCard(vm)
                }
                1 -> {
                    ItemUsageCard()

                            // 부활물약
                            ShopCard(
                                title = tr("💖 부활물약", "💖 Revive Potion", zh = "💖 复活药水", hi = "💖 रिवाइव पोशन", es = "💖 Poción de revivir", fr = "💖 Potion de résurrection", ar = "💖 جرعة الإحياء", de = "💖 Wiederbelebungstrank", pt = "💖 Poção de reviver", ru = "💖 Зелье оживления", ja = "💖 復活薬", th = "💖 ยาชุบชีวิต", vi = "💖 Thuốc hồi sinh", id = "💖 Ramuan Hidup", tw = "💖 復活藥水"),
                                desc = tr(
                    "내 차례에 터진(0마리) 방울 하나를 1마리로 살려요.\n한 판에 최대 ${Shop.MAX_REVIVES_PER_GAME}번 (랜덤 매칭 1번) · 쓸 때마다 1개 소모 · 온라인 대전 전용",
                    "On your turn, bring a popped (empty) bubble back with 1 critter.\nUp to ${Shop.MAX_REVIVES_PER_GAME} per game (1 in random matches) · 1 used each time · online only",
                    zh = "在你的回合，让一个破掉（空）的泡泡带着 1 只复活。\n每局最多 ${Shop.MAX_REVIVES_PER_GAME} 次（随机匹配 1 次） · 每次消耗 1 瓶 · 仅限在线对战", hi = "अपनी बारी में फटे (खाली) बबल को 1 जीव के साथ वापस लाएँ।\nहर गेम में अधिकतम ${Shop.MAX_REVIVES_PER_GAME} (रैंडम मैच में 1) · हर बार 1 खर्च · सिर्फ़ ऑनलाइन", es = "En tu turno, revive una burbuja reventada (vacía) con 1 bichito.\nHasta ${Shop.MAX_REVIVES_PER_GAME} por partida (1 en aleatorias) · gasta 1 cada vez · solo en línea", fr = "À ton tour, ranime une bulle éclatée (vide) avec 1 bestiole.\nJusqu’à ${Shop.MAX_REVIVES_PER_GAME} par partie (1 en aléatoire) · 1 utilisée à chaque fois · en ligne uniquement", ar = "في دورك، أعِد فقاعة منفجرة (فارغة) بمخلوق واحد.\nحتى ${Shop.MAX_REVIVES_PER_GAME} في كل مباراة (1 في العشوائية) · تُستهلك واحدة كل مرة · عبر الإنترنت فقط", de = "Hol in deinem Zug eine geplatzte (leere) Blase mit 1 Tierchen zurück.\nBis zu ${Shop.MAX_REVIVES_PER_GAME} pro Partie (1 im Zufallsmatch) · 1 pro Einsatz · nur online", pt = "Na sua vez, reviva uma bolha estourada (vazia) com 1 bichinho.\nAté ${Shop.MAX_REVIVES_PER_GAME} por partida (1 em aleatórias) · gasta 1 por uso · só online", ru = "В свой ход верните лопнувший (пустой) пузырь с 1 зверьком.\nДо ${Shop.MAX_REVIVES_PER_GAME} за партию (1 в случайном) · 1 за раз · только онлайн", ja = "自分の番に、割れた（空の）バブルを1匹で復活させます。\n1ゲーム最大${Shop.MAX_REVIVES_PER_GAME}回（ランダムマッチは1回） · 使うたびに1個消費 · オンライン対戦のみ", th = "ในตาของคุณ ทำให้ฟองที่แตก (ว่าง) กลับมาพร้อม 1 ตัว\nสูงสุด ${Shop.MAX_REVIVES_PER_GAME} ครั้งต่อเกม (จับคู่สุ่ม 1 ครั้ง) · ใช้ครั้งละ 1 · เฉพาะออนไลน์", vi = "Đến lượt, đưa bong bóng đã vỡ (trống) trở lại với 1 con.\nTối đa ${Shop.MAX_REVIVES_PER_GAME} lần mỗi trận (1 lần ở trận ngẫu nhiên) · mỗi lần dùng 1 · chỉ online", id = "Di giliranmu, kembalikan gelembung yang pecah (kosong) dengan 1 hewan.\nMaks ${Shop.MAX_REVIVES_PER_GAME} per laga (1 di laga acak) · 1 terpakai tiap kali · hanya online", tw = "在你的回合，讓一個破掉（空）的泡泡帶著 1 隻復活。\n每局最多 ${Shop.MAX_REVIVES_PER_GAME} 次（隨機配對 1 次） · 每次消耗 1 瓶 · 僅限線上對戰",
                    ),
                                price = Shop.POTION_PRICE,
                                owned = tr("보유 ${p.potions}개", "Owned: ${p.potions}", zh = "拥有：${p.potions}", hi = "पास में: ${p.potions}", es = "Tienes: ${p.potions}", fr = "Possédées : ${p.potions}", ar = "لديك: ${p.potions}", de = "Im Besitz: ${p.potions}", pt = "Você tem: ${p.potions}", ru = "Есть: ${p.potions}", ja = "所持：${p.potions}個", th = "มี ${p.potions}", vi = "Có: ${p.potions}", id = "Punya: ${p.potions}", tw = "擁有：${p.potions}"),
                                art = { PotionArt(Modifier.size(84.dp)) },
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    // 묶음 할인: 1 · 3 · 5 · 10개
                                    BundleButtons("POTION", p.score + p.coins, !ui.shopBusy) { qty, price ->
                                        val name = tr("부활물약", "Revive Potion", zh = "复活药水", hi = "रिवाइव पोशन", es = "Poción de revivir", fr = "Potion de résurrection", ar = "جرعة الإحياء", de = "Wiederbelebungstrank", pt = "Poção de reviver", ru = "Зелье оживления", ja = "復活薬", th = "ยาชุบชีวิต", vi = "Thuốc hồi sinh", id = "Ramuan Hidup", tw = "復活藥水")
                                        confirm = Purchase("POTION", if (qty == 1) name else "$name ×$qty", price, qty)
                                    }
                                    PotionAdButton(vm, p)
                                }
                            }

                            // 🫧 뽁뽁이: 장착해 두면 모든 대전에 1개, 막았을 때만 소모
                            ShopCard(
                                title = WrapText.title,
                                desc = WrapText.desc,
                                price = Shop.WRAP_PRICE,
                                owned = WrapText.owned(p.wraps) + if (p.wrapOn && p.wraps > 0) WrapText.equippedTag else "",
                                art = { Text("🫧", fontSize = 54.sp) },
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BundleButtons("WRAP", p.score + p.coins, !ui.shopBusy) { qty, price ->
                                        confirm = Purchase("WRAP", if (qty == 1) WrapText.name else "${WrapText.name} ×$qty", price, qty)
                                    }
                                    if (p.wraps > 0) {
                                        OutlinedButton(onClick = { vm.setWrap(!p.wrapOn) }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp)) {
                                            Text(if (p.wrapOn) WrapText.unequip else WrapText.equip, color = Ui.text, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }

                            // ✏️ 닉네임 변경권
                            ShopCard(
                                title = tr("✏️ 닉네임 변경권", "✏️ Rename Ticket", zh = "✏️ 改名券", es = "✏️ Cupón de cambio de apodo", fr = "✏️ Ticket de pseudo",
                                    de = "✏️ Namensticket", pt = "✏️ Cupom de troca de apelido", ru = "✏️ Талон смены ника", ja = "✏️ ニックネーム変更券", th = "✏️ ตั๋วเปลี่ยนชื่อ", vi = "✏️ Vé đổi tên", id = "✏️ Tiket Ganti Nama", hi = "✏️ निकनेम टिकट", ar = "✏️ تذكرة تغيير الاسم", tw = "✏️ 改名券"),
                                desc = tr("닉네임을 한 번 바꿀 수 있어요. 첫 변경은 무료!", "Change your nickname once. Your first change is free!",
                                    zh = "可以修改一次昵称。第一次免费！", es = "Cambia tu apodo una vez. ¡El primer cambio es gratis!", fr = "Change ton pseudo une fois. Le premier est gratuit !",
                                    de = "Ändere deinen Namen einmal. Die erste Änderung ist gratis!", pt = "Troque seu apelido uma vez. A primeira é grátis!",
                                    ru = "Смените ник один раз. Первая смена бесплатно!", ja = "ニックネームを1回変更できます。最初の変更は無料！", th = "เปลี่ยนชื่อเล่นได้ 1 ครั้ง ครั้งแรกฟรี!", vi = "Đổi biệt danh 1 lần. Lần đầu miễn phí!", id = "Ganti nama panggilan sekali. Ganti pertama gratis!", hi = "अपना निकनेम एक बार बदलें। पहली बार मुफ़्त!", ar = "غيّر اسمك المستعار مرة واحدة. التغيير الأول مجاني!", tw = "可以修改一次暱稱。第一次免費！") +
                                    (if (!p.freeRenameUsed) "\n" + tr("🎁 아직 무료 변경이 남아 있어요", "🎁 You still have a free change", zh = "🎁 你还有一次免费修改", es = "🎁 Aún tienes un cambio gratis",
                                        fr = "🎁 Il te reste un changement gratuit", de = "🎁 Du hast noch eine Gratis-Änderung", pt = "🎁 Você ainda tem uma troca grátis",
                                        ru = "🎁 У вас ещё есть бесплатная смена", ja = "🎁 無料変更がまだ残っています", th = "🎁 คุณยังเปลี่ยนฟรีได้", vi = "🎁 Bạn vẫn còn 1 lần đổi miễn phí", id = "🎁 Kamu masih punya ganti gratis", hi = "🎁 आपके पास अभी एक मुफ़्त बदलाव बाकी है", ar = "🎁 لا يزال لديك تغيير مجاني", tw = "🎁 你還有一次免費修改") else ""),
                                price = Shop.RENAME_PRICE,
                                owned = if (p.renameTickets > 0) tr("보유 ${p.renameTickets}장", "Owned: ${p.renameTickets}", zh = "拥有 ${p.renameTickets} 张", es = "Tienes: ${p.renameTickets}",
                                    fr = "Possédés : ${p.renameTickets}", de = "Im Besitz: ${p.renameTickets}", pt = "Você tem: ${p.renameTickets}", ru = "Есть: ${p.renameTickets}", ja = "所持 ${p.renameTickets}枚", th = "มี ${p.renameTickets}", vi = "Có: ${p.renameTickets}", id = "Punya: ${p.renameTickets}", hi = "पास में: ${p.renameTickets}", ar = "لديك: ${p.renameTickets}", tw = "擁有 ${p.renameTickets} 張") else null,
                                art = { Text("✏️", fontSize = 54.sp) },
                            ) {
                                Button(
                                    onClick = { confirm = Purchase("RENAME", tr("닉네임 변경권", "Rename Ticket", zh = "改名券", es = "Cupón de cambio", fr = "Ticket de pseudo", de = "Namensticket", pt = "Cupom de troca", ru = "Талон смены ника", ja = "変更券", th = "ตั๋วเปลี่ยนชื่อ", vi = "Vé đổi tên", id = "Tiket Ganti Nama", hi = "निकनेम टिकट", ar = "تذكرة تغيير الاسم", tw = "改名券"), Shop.RENAME_PRICE) },
                                    enabled = !ui.shopBusy && p.score + p.coins >= Shop.RENAME_PRICE,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                                ) { Text(tr("${Shop.RENAME_PRICE}점에 사기", "Buy for ${Shop.RENAME_PRICE} pts", zh = "${Shop.RENAME_PRICE} 分购买", es = "Comprar por ${Shop.RENAME_PRICE} pts", fr = "Acheter pour ${Shop.RENAME_PRICE} pts", de = "Für ${Shop.RENAME_PRICE} Pkt kaufen", pt = "Comprar por ${Shop.RENAME_PRICE} pts", ru = "Купить за ${Shop.RENAME_PRICE} очк.", ja = "${Shop.RENAME_PRICE}点で買う", th = "ซื้อ ${Shop.RENAME_PRICE} แต้ม", vi = "Mua ${Shop.RENAME_PRICE} điểm", id = "Beli ${Shop.RENAME_PRICE} poin", hi = "${Shop.RENAME_PRICE} अंक में खरीदें", ar = "اشترِ مقابل ${Shop.RENAME_PRICE} نقطة", tw = "${Shop.RENAME_PRICE} 分購買"), fontWeight = FontWeight.Bold) }
                            }

                            // ×3 점수 부스터
                            ShopCard(
                                title = tr("×3 점수 부스터", "x3 Score Booster", zh = "×3 分数加成", hi = "×3 स्कोर बूस्टर", es = "Potenciador x3",
                                    fr = "Booster x3", ar = "مضاعِف النقاط ×3", de = "x3-Punkte-Booster", pt = "Impulso de pontos x3",
                                    ru = "Бустер очков x3", ja = "×3 スコアブースター", th = "บูสเตอร์คะแนน x3", vi = "Booster điểm x3", id = "Booster Skor x3", tw = "×3 分數加成"),
                                desc = tr("켜두면 랜덤 매칭에서 이길 때 얻는 점수가 3배! 이긴 판에만 1개를 쓰고, 지면 그대로 남아요 (AI 대전에는 쓰지 않아요)",
                                    "When on, winning a random match triples your points! One is used only when you win — lose and you keep it (Not used in AI battles)",
                                    zh = "开启后，随机匹配获胜得分翻 3 倍！只有获胜时才使用 1 个，输了不扣（AI 对战不使用）", hi = "चालू होने पर रैंडम मैच जीतने पर अंक 3 गुना! सिर्फ़ जीतने पर 1 इस्तेमाल होगा — हारने पर बचा रहेगा (AI मुकाबलों में नहीं)", es = "Activado, si ganas una partida aleatoria tus puntos se triplican. Solo se gasta uno al ganar; si pierdes, lo conservas (No se usa contra la IA)", fr = "Activé, gagner un match aléatoire triple tes points ! Un n’est utilisé qu’en cas de victoire ; si tu perds, tu le gardes (Pas contre l’IA)", ar = "عند تشغيله تتضاعف نقاطك 3 مرات عند الفوز في مباراة عشوائية! يُستخدم واحد فقط عند الفوز، وإذا خسرت يبقى معك (لا يُستخدم ضد الذكاء الاصطناعي)", de = "Eingeschaltet gibt ein Sieg im Zufallsmatch 3-fache Punkte! Nur bei einem Sieg wird einer verbraucht – verlierst du, behältst du ihn (Nicht gegen die KI)", pt = "Ligado, vencer uma partida aleatória triplica seus pontos! Só é usado um quando você vence; se perder, continua com ele (Não é usado contra a IA)", ru = "Если включён, победа в случайном матче утраивает очки! Тратится 1 только при победе — при поражении остаётся (В боях с ИИ не тратится)", ja = "ONにするとランダムマッチで勝ったとき獲得点数が3倍！使うのは勝った試合だけで、負けたら減りません（AI対戦では使いません）", th = "เมื่อเปิดไว้ ชนะจับคู่สุ่มได้แต้ม 3 เท่า! ใช้ 1 อันเฉพาะตอนชนะ แพ้ก็ไม่เสีย (ไม่ใช้ในการแข่งกับ AI)", vi = "Khi bật, thắng trận ngẫu nhiên được gấp 3 điểm! Chỉ dùng 1 cái khi thắng — thua thì giữ lại (Không dùng khi đấu AI)", id = "Saat aktif, menang laga acak dapat poin 3 kali lipat! Terpakai 1 hanya saat menang — kalah tetap utuh (Tidak dipakai di laga AI)", tw = "開啟後，隨機配對獲勝得分翻 3 倍！只有獲勝時才使用 1 個，輸了不扣（AI 對戰不使用）"),
                                price = Shop.BOOST_PRICE,
                                owned = if (p.boosts > 0) {
                                    tr("보유 ${p.boosts}개", "Owned: ${p.boosts}", zh = "拥有 ${p.boosts} 个", hi = "पास में: ${p.boosts}", es = "Tienes: ${p.boosts}",
                                        fr = "Possédés : ${p.boosts}", ar = "لديك: ${p.boosts}", de = "Im Besitz: ${p.boosts}", pt = "Você tem: ${p.boosts}",
                                        ru = "Есть: ${p.boosts}", ja = "所持 ${p.boosts}個", th = "มี ${p.boosts}", vi = "Có: ${p.boosts}", id = "Punya: ${p.boosts}", tw = "擁有 ${p.boosts} 個") + if (p.boostOn) tr("  ·  🔥 사용 중", "  ·  🔥 On",
                                        zh = "  ·  🔥 使用中", hi = "  ·  🔥 चालू", es = "  ·  🔥 Activo", fr = "  ·  🔥 Activé", ar = "  ·  🔥 مُفعَّل",
                                        de = "  ·  🔥 An", pt = "  ·  🔥 Ligado", ru = "  ·  🔥 Вкл.", ja = "  ·  🔥 使用中", th = "  ·  🔥 เปิด", vi = "  ·  🔥 Bật", id = "  ·  🔥 Aktif", tw = "  ·  🔥 使用中") else ""
                                } else {
                                    null
                                },
                                art = { BoostArt() },
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    // 묶음 할인: 1 · 3 · 5 · 10개
                                    BundleButtons("BOOST", p.score + p.coins, !ui.shopBusy) { qty, price ->
                                        val name = tr("×3 부스터", "x3 booster", zh = "×3 加成", hi = "×3 बूस्टर", es = "potenciador x3",
                                            fr = "booster x3", ar = "المضاعِف ×3", de = "x3-Booster", pt = "impulso x3", ru = "бустер x3", ja = "×3 ブースター", th = "บูสเตอร์ x3", vi = "booster x3", id = "booster x3", tw = "×3 加成")
                                        confirm = Purchase("BOOST", if (qty == 1) name else "$name ×$qty", price, qty)
                                    }
                                    if (p.boosts > 0) {
                                        OutlinedButton(onClick = { vm.setBoost(!p.boostOn) }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp)) {
                                            Text(
                                                if (p.boostOn) tr("끄기", "Turn off", zh = "关闭", hi = "बंद करें", es = "Desactivar", fr = "Désactiver",
                                                    ar = "إيقاف", de = "Ausschalten", pt = "Desligar", ru = "Выключить", ja = "OFFにする", th = "ปิด", vi = "Tắt", id = "Matikan", tw = "關閉")
                                                else tr("켜기", "Turn on", zh = "开启", hi = "चालू करें", es = "Activar", fr = "Activer",
                                                    ar = "تشغيل", de = "Einschalten", pt = "Ligar", ru = "Включить", ja = "ONにする", th = "เปิด", vi = "Bật", id = "Nyalakan", tw = "開啟"),
                                                color = Ui.text, maxLines = 1, softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }

                            Text(ClockText.shopTitle, fontWeight = FontWeight.Black, fontSize = 17.sp, color = Ui.text, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                            Text(ClockText.shopNote, fontSize = 12.sp, color = Ui.text.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth())
                            Animal.entries.filter { it.consumable }.forEach { a ->
                                val count = p.animalCount(a)
                                val have = count > 0
                                val on = p.clock == a && have
                                ShopCard(
                                    title = a.label,
                                    desc = tr(
                    "⏱ 상대 턴 시간 ${Shop.DEFAULT_TURN_SEC}초 → ${a.opponentTurnSec}초",
                    "⏱ Opponent turn ${Shop.DEFAULT_TURN_SEC}s → ${a.opponentTurnSec}s",
                    zh = "⏱ 对手回合 ${Shop.DEFAULT_TURN_SEC}秒 → ${a.opponentTurnSec}秒", hi = "⏱ विरोधी की बारी ${Shop.DEFAULT_TURN_SEC}से → ${a.opponentTurnSec}से", es = "⏱ Turno del rival ${Shop.DEFAULT_TURN_SEC}s → ${a.opponentTurnSec}s", fr = "⏱ Tour adverse ${Shop.DEFAULT_TURN_SEC}s → ${a.opponentTurnSec}s", ar = "⏱ دور الخصم ${Shop.DEFAULT_TURN_SEC}ث ← ${a.opponentTurnSec}ث", de = "⏱ Gegnerzug ${Shop.DEFAULT_TURN_SEC}s → ${a.opponentTurnSec}s", pt = "⏱ Turno do rival ${Shop.DEFAULT_TURN_SEC}s → ${a.opponentTurnSec}s", ru = "⏱ Ход соперника ${Shop.DEFAULT_TURN_SEC}с → ${a.opponentTurnSec}с", ja = "⏱ 相手のターン ${Shop.DEFAULT_TURN_SEC}秒 → ${a.opponentTurnSec}秒", th = "⏱ ตาคู่แข่ง ${Shop.DEFAULT_TURN_SEC} วิ → ${a.opponentTurnSec} วิ", vi = "⏱ Lượt đối thủ ${Shop.DEFAULT_TURN_SEC}s → ${a.opponentTurnSec}s", id = "⏱ Giliran lawan ${Shop.DEFAULT_TURN_SEC} dtk → ${a.opponentTurnSec} dtk", tw = "⏱ 對手回合 ${Shop.DEFAULT_TURN_SEC}秒 → ${a.opponentTurnSec}秒",
                    ) + when (a) { Animal.SHEEP -> tr(" · 이기면 구름 둥실", " · win: floating clouds", zh = " · 获胜：云朵飘飘", hi = " · जीत: तैरते बादल", es = " · al ganar: nubes flotantes", fr = " · victoire : nuages flottants", ar = " · الفوز: سحب طافية", de = " · Sieg: schwebende Wolken", pt = " · vitória: nuvens flutuantes", ru = " · победа: плывущие облака", ja = " · 勝つと雲がふわふわ", th = " · ชนะ: เมฆลอยฟ่อง", vi = " · thắng: mây bồng bềnh", id = " · menang: awan melayang", tw = " · 獲勝：雲朵飄飄"); Animal.DOG -> tr(" · 이기면 발자국 콩콩", " · win: paw prints", zh = " · 获胜：小脚印", hi = " · जीत: पंजों के निशान", es = " · al ganar: huellas", fr = " · victoire : empreintes de pattes", ar = " · الفوز: آثار أقدام", de = " · Sieg: Pfotenabdrücke", pt = " · vitória: pegadas", ru = " · победа: следы лапок", ja = " · 勝つと足あとがぽんぽん", th = " · ชนะ: รอยเท้าป๊อกแป๊ก", vi = " · thắng: dấu chân lon ton", id = " · menang: jejak kaki", tw = " · 獲勝：小腳印"); else -> tr(" · 이기면 잎사귀 회오리", " · win: leaf whirl", zh = " · 获胜：树叶旋风", hi = " · जीत: पत्तियों का भँवर", es = " · al ganar: remolino de hojas", fr = " · victoire : tourbillon de feuilles", ar = " · الفوز: دوّامة أوراق", de = " · Sieg: Blätterwirbel", pt = " · vitória: redemoinho de folhas", ru = " · победа: вихрь листьев", ja = " · 勝つと葉っぱがくるくる", th = " · ชนะ: ลมหมุนใบไม้", vi = " · thắng: lốc lá xoáy", id = " · menang: pusaran daun", tw = " · 獲勝：樹葉旋風") },
                                    price = a.price,
                                    owned = when {
                                        have && on -> ClockText.ownedApplied(count)
                                        have -> tr("보유 ${count}개", "Owned: $count", zh = "拥有 $count 个", hi = "पास में: $count", es = "Tienes: $count",
                                            fr = "Possédés : $count", ar = "لديك: $count", de = "Im Besitz: $count", pt = "Você tem: $count",
                                            ru = "Есть: $count", ja = "所持 ${count}個", th = "มี ${count}", vi = "Có: ${count}", id = "Punya: ${count}", tw = "擁有 ${count} 個")
                                        else -> null
                                    },
                                    art = { Critter(Side.CAT, Modifier.size(84.dp), skin = a, happy = on) },
                                ) {
                                    // 묶음 할인: 1 · 3개
                                    BundleButtons(a.name, p.score + p.coins, !ui.shopBusy) { qty, price ->
                                        confirm = Purchase(a.name, if (qty == 1) a.label else "${a.label} ×$qty", price, qty)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (on) {
                                            OutlinedButton(onClick = { vm.applyClock(null) }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp)) {
                                                Text(ClockText.unapply, color = Ui.text)
                                            }
                                        } else if (have) {
                                            Button(
                                                onClick = { vm.applyClock(a) }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                                            ) { Text(ClockText.apply, fontWeight = FontWeight.Bold) }
                                        }
                                    }
                                }
                            }

                    // 🌈 땅: 최종 목표. 점수로만 (💰 상점 포인트는 결제로 살 수 있어서 못 씀), 한 번만
                    val landName = tr("땅", "Land", zh = "土地", ja = "土地", th = "ดินแดน", vi = "Vùng đất", id = "Lahan", hi = "ज़मीन", ar = "الأرض", es = "Tierra", fr = "Terre", de = "Land", pt = "Terra", ru = "Земля", tw = "土地")
                    ShopCard(
                        title = tr("🌈 땅", "🌈 Land", zh = "🌈 土地", ja = "🌈 土地", th = "🌈 ดินแดน", vi = "🌈 Vùng đất", id = "🌈 Lahan", hi = "🌈 ज़मीन", ar = "🌈 الأرض", es = "🌈 Tierra", fr = "🌈 Terre", de = "🌈 Land", pt = "🌈 Terra", ru = "🌈 Земля", tw = "🌈 土地"),
                        desc = tr(
                            "고양이 왕국 한가운데의 작은 땅 한 조각.\n이걸 사면… 독립을?!\n🎮 게임으로 모은 점수로만 살 수 있어요 (💰 상점 포인트 사용 불가)",
                            "A small patch of land in the middle of the Cat Kingdom.\nIf you buy it… independence?!\n🎮 Score earned in games only (💰 shop points can't be used)",
                            zh = "猫咪王国正中央的一小块土地。\n买下它……就能独立？！\n🎮 只能用游戏赢得的分数购买（不能用 💰 商店积分）",
                            ja = "ネコ王国のまんなかにある小さな土地。\nこれを買えば…独立！？\n🎮 ゲームで集めたスコアだけで買えます（💰 ショップポイントは使えません）", th = "ผืนดินเล็กๆ กลางอาณาจักรแมว\nถ้าซื้อได้… อิสรภาพ?!\n🎮 ใช้ได้แค่คะแนนจากเกม (ใช้ 💰 แต้มร้านค้าไม่ได้)", vi = "Một mảnh đất nhỏ giữa Vương quốc Mèo.\nNếu mua được… độc lập?!\n🎮 Chỉ dùng điểm kiếm từ trận (không dùng 💰 điểm cửa hàng)", id = "Sepetak lahan kecil di tengah Kerajaan Kucing.\nKalau dibeli… merdeka?!\n🎮 Hanya skor dari laga (💰 poin toko tidak bisa dipakai)", hi = "बिल्ली राज्य के बीचों-बीच ज़मीन का एक छोटा टुकड़ा।\nअगर इसे खरीद लें… तो आज़ादी?!\n🎮 सिर्फ़ गेम में कमाया स्कोर (💰 शॉप पॉइंट नहीं चलेंगे)", ar = "قطعة أرض صغيرة في قلب مملكة القطط.\nإن اشتريتها… استقلال؟!\n🎮 بالنقاط المكتسبة من المباريات فقط (لا تُقبل 💰 نقاط المتجر)", es = "Un pequeño terreno en medio del Reino Gatuno.\nSi lo compras… ¿independencia?!\n🎮 Solo con puntos ganados en partidas (no valen 💰 puntos de tienda)", fr = "Un petit bout de terre au milieu du Royaume des chats.\nSi tu l’achètes… l’indépendance ?!\n🎮 Seulement avec le score gagné en jeu (pas de 💰 points boutique)", de = "Ein kleines Stück Land mitten im Katzenreich.\nWenn du es kaufst … Unabhängigkeit?!\n🎮 Nur mit im Spiel verdienten Punkten (keine 💰 Shop-Punkte)", pt = "Um pedacinho de terra no meio do Reino dos Gatos.\nSe você comprar… independência?!\n🎮 Só com pontos ganhos em partidas (💰 pontos da loja não valem)", ru = "Маленький участок земли посреди Кошачьего королевства.\nКупите его… и независимость?!\n🎮 Только за очки из игр (💰 очки магазина не подходят)", tw = "貓咪王國正中央的一小塊土地。\n買下它……就能獨立？！\n🎮 只能用遊戲贏得的分數購買（不能用 💰 商店積分）",
                        ) + "\n" + tr(
                            "🌾 매일 출석 때 💰 +${Shop.LAND_HARVEST_COINS} 수확 · 🚩 공격하면 무지개 깃발 · 🏳️ 대전 입장 연출",
                            "🌾 💰 +${Shop.LAND_HARVEST_COINS} harvest every check-in · 🚩 rainbow flag on attacks · 🏳️ battle entrance",
                            zh = "🌾 每天签到收获 💰 +${Shop.LAND_HARVEST_COINS} · 🚩 攻击时插上彩虹旗 · 🏳️ 对战入场特效",
                            ja = "🌾 毎日の出席で 💰 +${Shop.LAND_HARVEST_COINS} 収穫 · 🚩 攻撃で虹の旗 · 🏳️ 対戦入場演出", th = "🌾 💰 +${Shop.LAND_HARVEST_COINS} ทุกครั้งที่เช็กอิน · 🚩 ธงสายรุ้งเมื่อโจมตี · 🏳️ ฉากเข้าแข่ง", vi = "🌾 💰 +${Shop.LAND_HARVEST_COINS} mỗi lần điểm danh · 🚩 cờ cầu vồng khi tấn công · 🏳️ màn ra sân", id = "🌾 💰 +${Shop.LAND_HARVEST_COINS} panen tiap absen · 🚩 bendera pelangi saat menyerang · 🏳️ pintu masuk laga", hi = "🌾 हर हाज़िरी पर 💰 +${Shop.LAND_HARVEST_COINS} फ़सल · 🚩 हमले पर इंद्रधनुषी झंडा · 🏳️ मुकाबले में खास एंट्री", ar = "🌾 حصاد 💰 +${Shop.LAND_HARVEST_COINS} مع كل تسجيل حضور · 🚩 علم قوس قزح عند الهجوم · 🏳️ دخول مميز للمباراة", es = "🌾 Cosecha 💰 +${Shop.LAND_HARVEST_COINS} en cada asistencia · 🚩 bandera arcoíris al atacar · 🏳️ entrada a la batalla", fr = "🌾 Récolte 💰 +${Shop.LAND_HARVEST_COINS} à chaque présence · 🚩 drapeau arc-en-ciel en attaque · 🏳️ entrée en combat", de = "🌾 Ernte 💰 +${Shop.LAND_HARVEST_COINS} bei jedem Check-in · 🚩 Regenbogenflagge beim Angriff · 🏳️ Auftritt zum Duellstart", pt = "🌾 Colheita 💰 +${Shop.LAND_HARVEST_COINS} a cada presença · 🚩 bandeira arco-íris ao atacar · 🏳️ entrada na batalha", ru = "🌾 Урожай 💰 +${Shop.LAND_HARVEST_COINS} за каждую отметку · 🚩 радужный флаг при атаке · 🏳️ выход на бой", tw = "🌾 每天簽到收穫 💰 +${Shop.LAND_HARVEST_COINS} · 🚩 攻擊時插上彩虹旗 · 🏳️ 對戰入場特效",
                        ),
                        price = Shop.LAND_PRICE,
                        owned = if (p.land) tr("🌈 우리 땅!", "🌈 Ours!", zh = "🌈 我们的土地！", ja = "🌈 ぼくらの土地！", th = "🌈 ของเรา!", vi = "🌈 Của ta!", id = "🌈 Milik kita!", hi = "🌈 हमारी है!", ar = "🌈 أرضنا!", es = "🌈 ¡Es nuestra!", fr = "🌈 À nous !", de = "🌈 Unser!", pt = "🌈 É nossa!", ru = "🌈 Наша!", tw = "🌈 我們的土地！") else null,
                        art = { LandArt(Modifier.size(88.dp)) },
                    ) {
                        if (p.land) {
                            Button(
                                onClick = vm::showLandEnding, shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                            ) { Text(tr("엔딩 다시 보기", "Watch the ending again", zh = "再看一次结局", ja = "エンディングをもう一度", th = "ดูฉากจบอีกครั้ง", vi = "Xem lại đoạn kết", id = "Tonton ending lagi", hi = "अंत फिर से देखें", ar = "شاهد النهاية مجددًا", es = "Ver el final otra vez", fr = "Revoir la fin", de = "Ende noch mal ansehen", pt = "Ver o final de novo", ru = "Посмотреть финал снова", tw = "再看一次結局"), fontWeight = FontWeight.Bold) }
                        } else {
                            Button(
                                onClick = { confirm = Purchase("LAND", landName, Shop.LAND_PRICE) },
                                enabled = !ui.shopBusy && p.score >= Shop.LAND_PRICE,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                            ) {
                                Text(
                                    if (p.score >= Shop.LAND_PRICE) tr("점수 ${Shop.LAND_PRICE}점에 사기", "Buy for ${Shop.LAND_PRICE} score", zh = "用 ${Shop.LAND_PRICE} 分购买", ja = "スコア${Shop.LAND_PRICE}点で買う", th = "ซื้อด้วยคะแนน ${Shop.LAND_PRICE}", vi = "Mua bằng ${Shop.LAND_PRICE} điểm hạng", id = "Beli dengan ${Shop.LAND_PRICE} skor", hi = "${Shop.LAND_PRICE} स्कोर में खरीदें", ar = "اشترِ مقابل ${Shop.LAND_PRICE} نقطة", es = "Comprar por ${Shop.LAND_PRICE} puntos", fr = "Acheter pour ${Shop.LAND_PRICE} de score", de = "Für ${Shop.LAND_PRICE} Punkte kaufen", pt = "Comprar por ${Shop.LAND_PRICE} pontos", ru = "Купить за ${Shop.LAND_PRICE} очков", tw = "用 ${Shop.LAND_PRICE} 分購買")
                                    else tr("${Shop.LAND_PRICE - p.score}점 더 모아요", "${Shop.LAND_PRICE - p.score} more to go", zh = "还差 ${Shop.LAND_PRICE - p.score} 分", ja = "あと${Shop.LAND_PRICE - p.score}点", th = "อีก ${Shop.LAND_PRICE - p.score}", vi = "Còn ${Shop.LAND_PRICE - p.score} nữa", id = "Kurang ${Shop.LAND_PRICE - p.score} lagi", hi = "${Shop.LAND_PRICE - p.score} और चाहिए", ar = "باقي ${Shop.LAND_PRICE - p.score}", es = "Faltan ${Shop.LAND_PRICE - p.score}", fr = "Encore ${Shop.LAND_PRICE - p.score}", de = "Noch ${Shop.LAND_PRICE - p.score}", pt = "Faltam ${Shop.LAND_PRICE - p.score}", ru = "Осталось ${Shop.LAND_PRICE - p.score}", tw = "還差 ${Shop.LAND_PRICE - p.score} 分"),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                else -> {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("✨ 스킨 (한 번 사면 계속)", "✨ Skins (yours forever)", zh = "✨ 皮肤（买一次永久拥有）", hi = "✨ स्किन (हमेशा के लिए)",
                            es = "✨ Aspectos (para siempre)", fr = "✨ Skins (à vie)", ar = "✨ الأشكال (لك للأبد)", de = "✨ Skins (für immer)",
                            pt = "✨ Skins (para sempre)", ru = "✨ Скины (навсегда)", ja = "✨ スキン（買い切り）", th = "✨ สกิน (เป็นของคุณตลอดไป)", vi = "✨ Skin (của bạn mãi mãi)", id = "✨ Skin (milikmu selamanya)", tw = "✨ 造型（買一次永久擁有）"),
                        fontWeight = FontWeight.Black, fontSize = 20.sp, color = Ui.text, modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        tr("승패에는 영향이 없어요. 💰 복햄이 · 📜 출석 햄스터 · 🔥 불꽃 햄스터는 상점 포인트 보너스가 있어요",
                            "No effect on winning. 💰 Lucky, 📜 Check-in and 🔥 Fire Hamsters give shop-point bonuses",
                            zh = "不影响胜负。💰 招财猫 · 🐼 熊猫 · 🔥 火焰仓鼠有商店积分奖励", es = "No afectan al resultado. 💰 Gato, 🐼 Panda y 🔥 Hámster de fuego dan puntos de tienda",
                            fr = "Aucun effet sur la victoire. 💰 Chat, 🐼 Panda et 🔥 Hamster de feu donnent des points boutique", de = "Kein Einfluss auf Sieg. 💰 Katze, 🐼 Panda und 🔥 Feuerhamster geben Shop-Punkte",
                            pt = "Não afetam a vitória. 💰 Gato, 🐼 Panda e 🔥 Hamster de fogo dão pontos da loja", ru = "На победу не влияют. 💰 Котик, 🐼 Панда и 🔥 Огненный хомяк дают очки магазина",
                            ja = "勝敗には影響なし。💰 まねきネコ · 🐼 パンダ · 🔥 ほのおハムスターはポイントボーナスあり", th = "ไม่มีผลต่อการชนะ แฮมสเตอร์ 💰 นำโชค 📜 เช็กอิน และ 🔥 ไฟ ให้โบนัสแต้มร้านค้า", vi = "Không ảnh hưởng thắng thua. Hamster 💰 May mắn, 📜 Điểm danh và 🔥 Lửa cho thưởng điểm cửa hàng", id = "Tidak memengaruhi menang. Hamster 💰 Hoki, 📜 Absen, dan 🔥 Api memberi bonus poin toko", hi = "जीत पर कोई असर नहीं। 💰 लकी, 📜 हाज़िरी और 🔥 आग हैम्स्टर शॉप पॉइंट बोनस देते हैं", ar = "لا تأثير على الفوز. هامستر 💰 الحظ و📜 الحضور و🔥 النار تمنح مكافآت من نقاط المتجر", tw = "不影響勝負。💰 招財貓 · 🐼 熊貓 · 🔥 火焰倉鼠有商店積分獎勵"),
                        fontSize = 12.sp, color = Ui.text.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(tr("👆 캐릭터를 누르면 자세한 설명과 사기·장착 버튼이 나와요", "👆 Tap a character for details and to buy or equip", zh = "👆 点角色可查看详情并购买或装备", hi = "👆 विवरण और खरीदने/लगाने के लिए किरदार दबाएँ", es = "👆 Toca un personaje para ver detalles y comprar o equipar", fr = "👆 Touche un perso pour voir les détails et l’acheter ou l’équiper", ar = "👆 اضغط على شخصية لرؤية التفاصيل والشراء أو التجهيز", de = "👆 Tippe auf eine Figur für Details, Kauf oder Ausrüsten", pt = "👆 Toque num personagem para ver detalhes e comprar ou equipar", ru = "👆 Нажмите на персонажа, чтобы увидеть описание, купить или надеть", ja = "👆 キャラをタップすると詳しい説明と購入・装備ボタンが出るよ", th = "👆 แตะตัวละครเพื่อดูรายละเอียดและซื้อหรือใส่", vi = "👆 Chạm vào nhân vật để xem chi tiết và mua hoặc dùng", id = "👆 Ketuk karakter untuk detail dan beli atau pakai", tw = "👆 點角色可查看詳情並購買或裝備"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ui.accent, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    // 싼 것부터 (기간 한정은 맨 앞), 🐹 무료 햄스터는 처음, 🦄 계급 캐릭터는 맨 끝
                    val grid = listOf(Animal.HAMSTER) +
                        Animal.entries.filter { it.cosmetic && !it.retired && (it.onSale(now) || it in p.skins) }
                            .sortedWith(compareBy<Animal>({ !(it.limited && it.onSale(now)) }, { it.price })) +
                        Animal.entries.filter { it.rankOnly }
                    grid.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { a -> SkinTile(a, p, now, Modifier.weight(1f)) { detail = a } }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        }
    }

    // ✨ 스킨 자세히 보기: 큰 그림 · 설명 · 사기/장착
    val d = detail
    if (p != null && d != null) LobbyPopup(d.label, onDismiss = { detail = null }) {
        when {
            d == Animal.HAMSTER -> {
                    // 무료 햄스터 옷: 사지 않고 바로 장착 (모습만 바뀌고 효과 없음)
                    val hamOn = p.equipped == Animal.HAMSTER
                    ShopCard(
                        vertical = true,
                        title = tr("🐹 햄스터", "🐹 Hamster", zh = "🐹 仓鼠", hi = "🐹 हैम्स्टर", es = "🐹 Hámster", fr = "🐹 Hamster", ar = "🐹 هامستر", de = "🐹 Hamster", pt = "🐹 Hamster", ru = "🐹 Хомяк", ja = "🐹 ハムスター", th = "🐹 แฮมสเตอร์", vi = "🐹 Hamster", id = "🐹 Hamster", tw = "🐹 倉鼠"),
                        desc = tr(
                            "🎁 무료! 내 캐릭터를 햄스터로 바꿔요.\n효과는 없고 몇 판을 해도 줄지 않아요 (모든 대전에서 모습만)",
                            "🎁 Free! Turn your character into a hamster.\nNo effect and never used up (look only, in every battle)",
                            zh = "🎁 免费！把你的角色换成仓鼠。\n没有效果，也不会消耗（所有对战中仅外观）",
                            hi = "🎁 मुफ़्त! अपने किरदार को हैम्स्टर बनाएँ।\nकोई असर नहीं, कभी खत्म नहीं होता (हर मुकाबले में सिर्फ़ रूप)",
                            es = "🎁 ¡Gratis! Convierte tu personaje en hámster.\nSin efecto y nunca se gasta (solo aspecto, en todas las batallas)",
                            fr = "🎁 Gratuit ! Transforme ton perso en hamster.\nAucun effet, jamais consommé (look seulement, dans tous les combats)",
                            ar = "🎁 مجانًا! حوّل شخصيتك إلى هامستر.\nبلا تأثير ولا يُستهلك أبدًا (الشكل فقط في كل المعارك)",
                            de = "🎁 Gratis! Mach deine Figur zum Hamster.\nKein Effekt, wird nie verbraucht (nur Look, in jedem Duell)",
                            pt = "🎁 Grátis! Transforme seu personagem em hamster.\nSem efeito e nunca acaba (só visual, em todas as batalhas)",
                            ru = "🎁 Бесплатно! Превратите персонажа в хомяка.\nБез эффекта и не тратится (только вид, в любом бою)",
                            ja = "🎁 無料！自分のキャラをハムスターに。\n効果なし・減りません（どの対戦でも見た目だけ）", th = "🎁 ฟรี! เปลี่ยนตัวละครเป็นแฮมสเตอร์\nไม่มีผลและไม่หมด (แค่หน้าตา ทุกการแข่ง)", vi = "🎁 Miễn phí! Biến nhân vật thành hamster.\nKhông có hiệu ứng, không bao giờ hết (chỉ ngoại hình, mọi trận)", id = "🎁 Gratis! Ubah karaktermu jadi hamster.\nTanpa efek dan tak pernah habis (tampilan saja, di semua laga)", tw = "🎁 免費！把你的角色換成倉鼠。\n沒有效果，也不會消耗（所有對戰中僅外觀）",
                        ),
                        price = null,
                        owned = if (hamOn) tr("✅ 장착 중", "✅ Equipped", zh = "✅ 已装备", hi = "✅ लगाया हुआ", es = "✅ Equipado", fr = "✅ Équipé", ar = "✅ مُجهَّز", de = "✅ Ausgerüstet", pt = "✅ Equipado", ru = "✅ Надето", ja = "✅ 装備中", th = "✅ ใส่อยู่", vi = "✅ Đang dùng", id = "✅ Dipakai", tw = "✅ 已裝備") else null,
                        art = { Critter(Side.HAMSTER, Modifier.size(84.dp), skin = Animal.HAMSTER, happy = hamOn) },
                    ) {
                        if (hamOn) {
                            OutlinedButton(onClick = { vm.equip(null) }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp)) {
                                Text(tr("장착 해제", "Unequip", zh = "卸下", hi = "हटाएँ", es = "Quitar", fr = "Retirer", ar = "إزالة", de = "Ablegen", pt = "Desequipar", ru = "Снять", ja = "外す", th = "ถอด", vi = "Tháo", id = "Lepas", tw = "卸下"), color = Ui.text)
                            }
                        } else {
                            Button(
                                onClick = { vm.equip(Animal.HAMSTER) }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                            ) { Text(tr("무료로 장착", "Equip for free", zh = "免费装备", hi = "मुफ़्त में लगाएँ", es = "Equipar gratis", fr = "Équiper gratuitement", ar = "تجهيز مجانًا", de = "Gratis ausrüsten", pt = "Equipar grátis", ru = "Надеть бесплатно", ja = "無料で装備", th = "ใส่ฟรี", vi = "Trang bị miễn phí", id = "Pakai gratis", tw = "免費裝備"), fontWeight = FontWeight.Bold) }
                        }
                    }
            }
            d.rankOnly -> {
                val a = d
                        val unlocked = p.score >= a.rankMin
                        val on = p.equipped == a
                        ShopCard(
                            vertical = true,
                            title = a.label,
                            desc = unicornDesc(p, a.rankMin) + "\n" + markDesc(a),
                            price = null,
                            owned = when {
                                on -> tr("✅ 장착 중", "✅ Equipped", zh = "✅ 已装备", es = "✅ Equipado", fr = "✅ Équipé", de = "✅ Ausgerüstet", pt = "✅ Equipado", ru = "✅ Надето", ja = "✅ 装備中", th = "✅ ใส่อยู่", vi = "✅ Đang dùng", id = "✅ Dipakai", hi = "✅ लगाया हुआ", ar = "✅ مُجهَّز", tw = "✅ 已裝備")
                                unlocked -> tr("💎 해금됨", "💎 Unlocked", zh = "💎 已解锁", es = "💎 Desbloqueado", fr = "💎 Débloqué", de = "💎 Freigeschaltet", pt = "💎 Desbloqueado", ru = "💎 Открыто", ja = "💎 解放済み", th = "💎 ปลดล็อกแล้ว", vi = "💎 Đã mở khóa", id = "💎 Terbuka", hi = "💎 खुल गया", ar = "💎 مفتوح", tw = "💎 已解鎖")
                                else -> tr("🔒 앞으로 ${a.rankMin - p.score}점", "🔒 ${a.rankMin - p.score} pts to go", zh = "🔒 还差 ${a.rankMin - p.score} 分", es = "🔒 Faltan ${a.rankMin - p.score} pts",
                                    fr = "🔒 Encore ${a.rankMin - p.score} pts", de = "🔒 Noch ${a.rankMin - p.score} Pkt", pt = "🔒 Faltam ${a.rankMin - p.score} pts", ru = "🔒 Ещё ${a.rankMin - p.score} очк.", ja = "🔒 あと${a.rankMin - p.score}点", th = "🔒 อีก ${a.rankMin - p.score} แต้ม", vi = "🔒 Còn ${a.rankMin - p.score} điểm", id = "🔒 Kurang ${a.rankMin - p.score} poin", hi = "🔒 ${a.rankMin - p.score} अंक बाकी", ar = "🔒 باقي ${a.rankMin - p.score} نقطة", tw = "🔒 還差 ${a.rankMin - p.score} 分")
                            },
                            art = { Critter(Side.HAMSTER, Modifier.size(84.dp).alpha(if (unlocked) 1f else 0.55f), skin = a, happy = on) },
                        ) {
                            when {
                                on -> OutlinedButton(onClick = { vm.equip(null) }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp)) {
                                    Text(tr("장착 해제", "Unequip", zh = "卸下", es = "Quitar", fr = "Retirer", de = "Ablegen", pt = "Desequipar", ru = "Снять", ja = "外す", th = "ถอด", vi = "Tháo", id = "Lepas", hi = "हटाएँ", ar = "إزالة", tw = "卸下"), color = Ui.text)
                                }
                                else -> Button(
                                    onClick = { vm.equip(a) }, enabled = unlocked && !ui.shopBusy, shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                                ) { Text(if (unlocked) tr("장착하기", "Equip", zh = "装备", es = "Equipar", fr = "Équiper", de = "Ausrüsten", pt = "Equipar", ru = "Надеть", ja = "装備する", th = "ใส่", vi = "Trang bị", id = "Pakai", hi = "लगाएँ", ar = "تجهيز", tw = "裝備") else "🔒", fontWeight = FontWeight.Bold) }
                            }
                        }
            }
            else -> {
                val a = d
                        val have = a in p.skins
                        val selling = a.onSale(now)
                        val on = p.equipped == a
                        val side = if (a.looksLikeCat) Side.CAT else Side.HAMSTER
                        ShopCard(
                            vertical = true,
                            title = if (a.limited) "${a.label}  ${LimitedText.badge}" else a.label,
                            lead = if (a.limited) limitedLine(a, now) else null,
                            desc = skinDesc(a, p) + "\n" + markDesc(a),
                            price = if (have) null else a.price,
                            owned = when {
                                on -> tr("✅ 장착 중", "✅ Equipped", zh = "✅ 已装备", hi = "✅ लगाया हुआ", es = "✅ Equipado", fr = "✅ Équipé", ar = "✅ مُجهَّز", de = "✅ Ausgerüstet", pt = "✅ Equipado", ru = "✅ Надето", ja = "✅ 装備中", th = "✅ ใส่อยู่", vi = "✅ Đang dùng", id = "✅ Dipakai", tw = "✅ 已裝備")
                                have -> tr("💎 보유 중", "💎 Owned", zh = "💎 已拥有", es = "💎 Tuyo", fr = "💎 Possédé", de = "💎 Im Besitz", pt = "💎 Seu", ru = "💎 Есть", ja = "💎 所持中", th = "💎 มีแล้ว", vi = "💎 Đã có", id = "💎 Dimiliki", hi = "💎 आपके पास है", ar = "💎 تملكه", tw = "💎 已擁有")
                                else -> null
                            },
                            art = { Critter(side, Modifier.size(84.dp), skin = a, happy = on, ribbons = if (a == Animal.RABBIT) p.winStreak.coerceIn(0, Shop.RABBIT_MAX_RIBBONS).coerceAtLeast(if (have) 0 else 3) else 0) },
                        ) {
                            when {
                                on -> OutlinedButton(onClick = { vm.equip(null) }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp)) {
                                    Text(tr("장착 해제", "Unequip", zh = "卸下", hi = "हटाएँ", es = "Quitar", fr = "Retirer", ar = "إزالة", de = "Ablegen", pt = "Desequipar", ru = "Снять", ja = "外す", th = "ถอด", vi = "Tháo", id = "Lepas", tw = "卸下"), color = Ui.text)
                                }
                                have -> Button(
                                    onClick = { vm.equip(a) }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                                ) { Text(tr("장착하기", "Equip", zh = "装备", hi = "लगाएँ", es = "Equipar", fr = "Équiper", ar = "تجهيز", de = "Ausrüsten", pt = "Equipar", ru = "Надеть", ja = "装備する", th = "ใส่", vi = "Trang bị", id = "Pakai", tw = "裝備"), fontWeight = FontWeight.Bold) }
                                else -> Button(
                                    onClick = { confirm = Purchase(a.name, a.label, a.price) },
                                    enabled = !ui.shopBusy && selling && p.score + p.coins >= a.price,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                                ) { Text(tr("${a.price}점에 사기", "Buy for ${a.price} pts", zh = "${a.price} 分购买", hi = "${a.price} अंक में खरीदें", es = "Comprar por ${a.price} pts", fr = "Acheter pour ${a.price} pts", ar = "اشترِ مقابل ${a.price} نقطة", de = "Für ${a.price} Pkt kaufen", pt = "Comprar por ${a.price} pts", ru = "Купить за ${a.price} очк.", ja = "${a.price}点で買う", th = "ซื้อ ${a.price} แต้ม", vi = "Mua ${a.price} điểm", id = "Beli ${a.price} poin", tw = "${a.price} 分購買"), fontWeight = FontWeight.Bold) }
                            }
                            if (have && a == Animal.TWIN) {
                                OutlinedButton(onClick = { twinPicker = true }, enabled = !ui.shopBusy, shape = RoundedCornerShape(16.dp)) {
                                    Text(CharText.twinPickButton, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (have) LobbyMusicButton(a)
                        }
            }
        }
    }
    if (p != null) {
        if (twinPicker) TwinPickDialog(p, onSave = { vm.setTwinPick(it); twinPicker = false }, onClose = { twinPicker = false })
    }


    confirm?.let { (item, label, price, qty) ->
        // 상점 포인트 먼저, 모자라면 랭킹 점수 (서버와 같은 규칙). 🌈 땅은 랭킹 점수로만
        val fromCoins = if (item == "LAND") 0 else minOf(p?.coins ?: 0, price)
        val fromScore = price - fromCoins
        // 모자라는 만큼 계급·랭킹 점수에서 빠짐 (🌈 땅은 전부 랭킹 점수로)
        val after = p?.score ?: 0
        val left = after - fromScore
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(tr("$label 살까요?", "Buy $label?", zh = "购买 ${label}？", hi = "$label खरीदें?", es = "¿Comprar $label?", fr = "Acheter $label ?", ar = "شراء ${label}؟", de = "$label kaufen?", pt = "Comprar $label?", ru = "Купить $label?", ja = "${label}を買いますか？", th = "ซื้อ ${label} ไหม?", vi = "Mua ${label}?", id = "Beli ${label}?", tw = "購買 ${label}？"), fontWeight = FontWeight.Black) },
            text = {
                Column {
                    Text(tr(
                        "💰 상점 포인트 $fromCoins + 점수 $fromScore 사용\n남는 점수: ${left}점",
                        "Uses 💰 $fromCoins shop points + $fromScore score\nScore left: $left",
                        zh = "使用 💰 商店积分 $fromCoins + 分数 $fromScore\n剩余分数：$left",
                        hi = "💰 $fromCoins शॉप पॉइंट + $fromScore स्कोर लगेगा\nबचा स्कोर: $left",
                        es = "Usa 💰 $fromCoins puntos de tienda + $fromScore de puntuación\nPuntuación restante: $left",
                        fr = "Utilise 💰 $fromCoins points boutique + $fromScore de score\nScore restant : $left",
                        ar = "يستخدم 💰 $fromCoins من نقاط المتجر + $fromScore من النقاط\nالمتبقي: $left",
                        de = "Nutzt 💰 $fromCoins Shop-Punkte + $fromScore Punktestand\nVerbleibend: $left",
                        pt = "Usa 💰 $fromCoins pontos da loja + $fromScore de pontuação\nPontuação restante: $left",
                        ru = "Будет списано 💰 $fromCoins очков магазина + $fromScore счёта\nОстанется: $left",
                        ja = "💰 ショップポイント${fromCoins} + スコア${fromScore}を使用\n残りスコア：$left", th = "ใช้ 💰 ${fromCoins} แต้มร้านค้า + คะแนน ${fromScore}\nคะแนนเหลือ: ${left}", vi = "Dùng 💰 ${fromCoins} điểm cửa hàng + ${fromScore} điểm hạng\nĐiểm còn: ${left}", id = "Pakai 💰 ${fromCoins} poin toko + ${fromScore} skor\nSisa skor: ${left}", tw = "使用 💰 商店積分 ${fromCoins} + 分數 ${fromScore}\n剩餘分數：${left}",
                    ), fontWeight = FontWeight.Bold)
                    if (fromScore > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(tr("🏅 계급·랭킹 점수에서 빠져요", "🏅 This comes out of your rank score", zh = "🏅 将从等级和排行榜分数中扣除", hi = "🏅 यह आपके रैंक स्कोर से कटेगा", es = "🏅 Se descuenta de tu puntuación de rango", fr = "🏅 C’est retiré de ton score de rang", ar = "🏅 تُخصم من نقاط رتبتك", de = "🏅 Wird von deinen Rangpunkten abgezogen", pt = "🏅 Sai da sua pontuação de ranking", ru = "🏅 Спишется с рейтинговых очков", ja = "🏅 階級・ランキングスコアから引かれます", th = "🏅 หักจากคะแนนแรงก์", vi = "🏅 Trừ vào điểm hạng", id = "🏅 Dipotong dari skor peringkat", tw = "🏅 將從等級和排行榜分數中扣除"),
                            color = Ui.primaryDark, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { if (item == "LAND") vm.buyLand() else vm.buy(item, label, qty); confirm = null }) { Text(tr("살게요", "Buy", zh = "购买", hi = "खरीदें", es = "Comprar", fr = "Acheter", ar = "شراء", de = "Kaufen", pt = "Comprar", ru = "Купить", ja = "買う", th = "ซื้อ", vi = "Mua", id = "Beli", tw = "購買")) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(tr("취소", "Cancel", zh = "取消", hi = "रद्द करें", es = "Cancelar", fr = "Annuler", ar = "إلغاء", de = "Abbrechen", pt = "Cancelar", ru = "Отмена", ja = "キャンセル", th = "ยกเลิก", vi = "Hủy", id = "Batal", tw = "取消")) } },
        )
    }
}

/** ⏱ 시계 햄스터 알림 카드 (게임 시작 때 위에서 내려옴) */
@Composable
private fun TimeHamsterAlert(a: Animal, mine: Boolean) {
    Row(
        Modifier
            .statusBarsPadding()
            .padding(top = 56.dp, start = 16.dp, end = 16.dp)
            .background(if (mine) Color(0xFFFFF3C4) else Color(0xFFFFE0E6), RoundedCornerShape(24.dp))
            .border(2.dp, if (mine) Color(0xFFFFC94D) else Color(0xFFFF8FA3), RoundedCornerShape(24.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Critter(Side.HAMSTER, Modifier.size(56.dp), skin = a, happy = mine)
        Spacer(Modifier.width(10.dp))
        Text(
            if (mine) tr("⏰ ${a.label} 사용!\n상대 턴이 ${a.opponentTurnSec}초로 줄어요", "⏰ ${a.label} used!\nYour rival's turn is ${a.opponentTurnSec}s",
                zh = "⏰ 使用了${a.label}！\n对手回合缩短为 ${a.opponentTurnSec} 秒", ja = "⏰ ${a.label}を使った！\n相手のターンは${a.opponentTurnSec}秒", th = "⏰ ใช้ ${a.label} แล้ว!\nตาของคู่แข่งเหลือ ${a.opponentTurnSec} วิ", vi = "⏰ Đã dùng ${a.label}!\nLượt đối thủ còn ${a.opponentTurnSec}s", id = "⏰ ${a.label} dipakai!\nGiliran lawan ${a.opponentTurnSec} dtk", hi = "⏰ ${a.label} इस्तेमाल हुआ!\nविरोधी की बारी ${a.opponentTurnSec} सेकंड", ar = "⏰ تم استخدام ${a.label}!\nدور خصمك ${a.opponentTurnSec} ث", es = "⏰ ¡Usaste ${a.label}!\nEl turno de tu rival es de ${a.opponentTurnSec} s", fr = "⏰ ${a.label} utilisé !\nLe tour de ton adversaire dure ${a.opponentTurnSec} s", de = "⏰ ${a.label} eingesetzt!\nDer Zug deines Gegners dauert ${a.opponentTurnSec} s", pt = "⏰ ${a.label} usado!\nO turno do rival é de ${a.opponentTurnSec} s", ru = "⏰ ${a.label} использован!\nХод соперника — ${a.opponentTurnSec} с", tw = "⏰ 使用了${a.label}！\n對手回合縮短為 ${a.opponentTurnSec} 秒")
            else tr("⏰ 상대가 ${a.label}을(를) 썼어요!\n내 턴이 ${a.opponentTurnSec}초로 줄어요", "⏰ Your rival used ${a.label}!\nYour turn is ${a.opponentTurnSec}s",
                zh = "⏰ 对手用了${a.label}！\n你的回合缩短为 ${a.opponentTurnSec} 秒", ja = "⏰ 相手が${a.label}を使った！\n自分のターンは${a.opponentTurnSec}秒", th = "⏰ คู่แข่งใช้ ${a.label}!\nตาของคุณเหลือ ${a.opponentTurnSec} วิ", vi = "⏰ Đối thủ dùng ${a.label}!\nLượt của bạn còn ${a.opponentTurnSec}s", id = "⏰ Lawan memakai ${a.label}!\nGiliranmu ${a.opponentTurnSec} dtk", hi = "⏰ विरोधी ने ${a.label} इस्तेमाल किया!\nआपकी बारी ${a.opponentTurnSec} सेकंड", ar = "⏰ استخدم خصمك ${a.label}!\nدورك ${a.opponentTurnSec} ث", es = "⏰ ¡Tu rival usó ${a.label}!\nTu turno es de ${a.opponentTurnSec} s", fr = "⏰ Ton adversaire a utilisé ${a.label} !\nTon tour dure ${a.opponentTurnSec} s", de = "⏰ Dein Gegner hat ${a.label} eingesetzt!\nDein Zug dauert ${a.opponentTurnSec} s", pt = "⏰ O rival usou ${a.label}!\nSeu turno é de ${a.opponentTurnSec} s", ru = "⏰ Соперник использовал ${a.label}!\nВаш ход — ${a.opponentTurnSec} с", tw = "⏰ 對手用了${a.label}！\n你的回合縮短為 ${a.opponentTurnSec} 秒"),
            fontWeight = FontWeight.Black, fontSize = 16.sp, lineHeight = 22.sp, color = Ui.text,
        )
    }
}

/** 상점에서 살 것 (묶음이면 qty개) */
private data class Purchase(val item: String, val label: String, val price: Int, val qty: Int = 1)

/** 묶음 할인 버튼들: "1개 50점", "3개 135점 −10%" … 두 개씩 한 줄 */
@Composable
private fun BundleButtons(item: String, budget: Int, enabled: Boolean, onPick: (qty: Int, price: Int) -> Unit) {
    val list = Shop.bundles(item)
    val unit = list.first().second
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        list.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (qty, price) ->
                    val off = 100 - price * 100 / (unit * qty)
                    Button(
                        onClick = { onPick(qty, price) },
                        enabled = enabled && budget >= price,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (qty == 1) Ui.primary else Ui.accent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        // 글자 크기를 키운 폰에서도 잘리지 않게: 개수 / 가격 / 할인을 줄을 나눠 표시
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                tr("${qty}개", "×$qty", zh = "${qty} 个", ja = "${qty}個", th = "×${qty}", vi = "×${qty}", id = "×${qty}", hi = "×${qty}", ar = "×${qty}", es = "×${qty}", fr = "×${qty}", de = "×${qty}", pt = "×${qty}", ru = "×${qty}", tw = "${qty} 個"),
                                fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1, softWrap = false,
                            )
                            Text(
                                tr("${price}점", "$price pts", zh = "${price} 分", es = "$price pts", fr = "$price pts",
                                    de = "$price Pkt", pt = "$price pts", ru = "$price очк.", ja = "${price}点", th = "${price} แต้ม", vi = "${price} điểm", id = "${price} poin", hi = "${price} अंक", ar = "${price} نقطة", tw = "${price} 分"),
                                fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false,
                            )
                            if (off > 0) Text("🔥 −$off%", fontWeight = FontWeight.Black, fontSize = 11.sp, color = Ui.gold, maxLines = 1, softWrap = false)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ShopCard(
    title: String,
    desc: String,
    /** 점수 가격 (null이면 표시 안 함) */
    price: Int?,
    owned: String?,
    art: @Composable () -> Unit,
    /** ✨ 스킨 자세히 보기 창: 큰 그림을 위에, 글과 버튼은 아래에 */
    vertical: Boolean = false,
    /** ⏳ 기간 한정 남은 시간처럼 설명 위에 굵게 강조할 한 줄 */
    lead: String? = null,
    action: @Composable () -> Unit,
) {
    if (vertical) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(180.dp).background(Brush.radialGradient(listOf(Color.White, Ui.bgTop)), RoundedCornerShape(36.dp)),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.scale(1.75f)) { art() } }
            Spacer(Modifier.height(10.dp))
            if (price != null) Text(tr("${price}점", "${price} pts", zh = "${price} 分", hi = "${price} अंक", es = "${price} pts", fr = "${price} pts", ar = "${price} نقطة", de = "${price} Pkt", pt = "${price} pts", ru = "${price} очк.", ja = "${price}点", th = "${price} แต้ม", vi = "${price} điểm", id = "${price} poin", tw = "${price} 分"), fontWeight = FontWeight.Black, fontSize = 20.sp, color = Ui.primaryDark)
            if (owned != null) Text(owned, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ui.accent)
            Spacer(Modifier.height(8.dp))
            if (!lead.isNullOrEmpty()) Text(lead, fontSize = 15.sp, fontWeight = FontWeight.Black, color = Ui.text, lineHeight = 20.sp, modifier = Modifier.fillMaxWidth())
            Text(desc, fontSize = 14.sp, color = Ui.text.copy(alpha = 0.85f), lineHeight = 20.sp, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            action()
        }
        return
    }
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(96.dp).background(Ui.bgTop, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center,
            ) { art() }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 제목이 길면 제목만 줄바꿈되고 가격은 한 줄로
                    Text(title, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Ui.text, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(6.dp))
if (price != null) Text(maxLines = 1, softWrap = false, text = tr("${price}점", "${price} pts", zh = "${price} 分", hi = "${price} अंक", es = "${price} pts", fr = "${price} pts", ar = "${price} نقطة", de = "${price} Pkt", pt = "${price} pts", ru = "${price} очк.", ja = "${price}点", th = "${price} แต้ม", vi = "${price} điểm", id = "${price} poin", tw = "${price} 分"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ui.primaryDark)
                }
                if (!lead.isNullOrEmpty()) Text(lead, fontSize = 14.sp, fontWeight = FontWeight.Black, color = Ui.text, lineHeight = 18.sp)
                Text(desc, fontSize = 13.sp, color = Ui.text.copy(alpha = 0.8f), lineHeight = 18.sp)
                if (owned != null) Text(owned, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.accent)
                Spacer(Modifier.height(6.dp))
                action()
            }
        }
    }
}

/** 🗂 상점 탭 줄 */
@Composable
private fun ShopTabs(selected: Int, labels: List<String>, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(50)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (on) Ui.primary else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 9.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, fontSize = 14.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                    color = if (on) Color.White else Ui.text, maxLines = 2, lineHeight = 16.sp,
                )
            }
        }
    }
}

/** ✨ 스킨 칸: 캐릭터 그림 + 이름 + 가격/상태 (누르면 자세히 보기) */
@Composable
private fun SkinTile(a: Animal, p: com.bubble.game.data.Profile, now: Long, modifier: Modifier, onClick: () -> Unit) {
    val on = p.equipped == a || (a == Animal.HAMSTER && p.equipped == Animal.HAMSTER)
    val have = a == Animal.HAMSTER || a in p.skins || (a.rankOnly && p.score >= a.rankMin)
    val side = if (a.looksLikeCat) Side.CAT else Side.HAMSTER
    // ⏳ 지금 파는 기간 한정 캐릭터는 주황 테두리 + 노란 바탕 + "기간 한정" 띠로 눈에 띄게
    val hot = a.limited && a.onSale(now)
    Column(
        modifier
            .shadow(if (on || hot) 4.dp else 1.dp, RoundedCornerShape(20.dp))
            .background(if (on) Color(0xFFFFF0F7) else if (hot) Color(0xFFFFF8DC) else Color.White, RoundedCornerShape(20.dp))
            .border(
                if (on || hot) 2.dp else 0.dp,
                if (on) Ui.primary else if (hot) Color(0xFFFF9F43) else Color.Transparent,
                RoundedCornerShape(20.dp),
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // ⏳ 기간 한정 띠는 그림 위에 따로 (캐릭터를 가리지 않게), 칸 높이가 같도록 그림을 조금 줄임
        if (hot) Text(
            LimitedText.badge, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, lineHeight = 13.sp,
            modifier = Modifier.background(Color(0xFFFF7A1A), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 1.dp),
        )
        Box(contentAlignment = Alignment.TopStart) {
            Critter(
                side, Modifier.size(if (hot) 62.dp else 78.dp).alpha(if (a.rankOnly && !have) 0.55f else 1f), skin = a, happy = on,
                ribbons = if (a == Animal.RABBIT) p.winStreak.coerceIn(0, Shop.RABBIT_MAX_RIBBONS).coerceAtLeast(if (a in p.skins) 0 else 3) else 0,
            )
            if (a.limited && !hot) Text(
                "⏳", fontSize = 13.sp,
                modifier = Modifier.background(Color(0xFFFFF3C4), CircleShape).padding(3.dp),
            )
        }
        Text(
            a.label, fontSize = 12.sp, fontWeight = FontWeight.Black, color = Ui.text,
            textAlign = TextAlign.Center, maxLines = 2, lineHeight = 14.sp, minLines = 2,
        )
        val (status, color) = when {
            on -> tr("✅ 장착 중", "✅ Equipped", zh = "✅ 已装备", hi = "✅ लगाया हुआ", es = "✅ Equipado", fr = "✅ Équipé", ar = "✅ مُجهَّز", de = "✅ Ausgerüstet", pt = "✅ Equipado", ru = "✅ Надето", ja = "✅ 装備中", th = "✅ ใส่อยู่", vi = "✅ Đang dùng", id = "✅ Dipakai", tw = "✅ 已裝備") to Ui.primaryDark
            a == Animal.HAMSTER -> tr("무료", "Free", zh = "免费", hi = "मुफ़्त", es = "Gratis", fr = "Gratuit", ar = "مجاني", de = "Gratis", pt = "Grátis", ru = "Бесплатно", ja = "無料", th = "ฟรี", vi = "Miễn phí", id = "Gratis", tw = "免費") to Color(0xFF2E9E5B)
            have -> tr("💎 보유", "💎 Owned", zh = "💎 已拥有", hi = "💎 आपका", es = "💎 Tuyo", fr = "💎 Possédé", ar = "💎 تملكه", de = "💎 Im Besitz", pt = "💎 Seu", ru = "💎 Есть", ja = "💎 所持", th = "💎 มีแล้ว", vi = "💎 Đã có", id = "💎 Dimiliki", tw = "💎 已擁有") to Ui.accent
            a.rankOnly -> "🔒 ${a.rankMin}" to Ui.text.copy(alpha = 0.6f)
            !a.onSale(now) -> "⏳ —" to Ui.text.copy(alpha = 0.6f)
            else -> "💰 ${a.price}" to Color(0xFFC88A00)
        }
        Text(status, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 하트 모양 병에 담긴 부활물약. */
@Composable
private fun PotionArt(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "potion")
    val wobble by t.animateFloat(-5f, 5f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "w")
    val tw by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1_200)), label = "tw")
    androidx.compose.foundation.Canvas(modifier.graphicsLayer { rotationZ = wobble }) {
        val w = size.width
        val h = size.height
        val c = androidx.compose.ui.geometry.Offset(w / 2, h * 0.6f)
        val r = w * 0.3f
        // 병목, 코르크
        drawRect(Color(0xFFE3F2FD), androidx.compose.ui.geometry.Offset(w * 0.42f, h * 0.18f), androidx.compose.ui.geometry.Size(w * 0.16f, h * 0.2f))
        drawRoundRect(Color(0xFFB7794A), androidx.compose.ui.geometry.Offset(w * 0.4f, h * 0.1f), androidx.compose.ui.geometry.Size(w * 0.2f, h * 0.1f), androidx.compose.ui.geometry.CornerRadius(6f))
        // 병
        drawCircle(Color(0xFFE3F2FD), r, c)
        // 하트 물약
        val heart = androidx.compose.ui.graphics.Path().apply {
            val hx = c.x
            val hy = c.y - r * 0.15f
            val k = r * 0.7f
            moveTo(hx, hy + k * 0.9f)
            cubicTo(hx - k * 1.3f, hy, hx - k * 0.6f, hy - k * 0.9f, hx, hy - k * 0.3f)
            cubicTo(hx + k * 0.6f, hy - k * 0.9f, hx + k * 1.3f, hy, hx, hy + k * 0.9f)
            close()
        }
        drawPath(heart, Color(0xFFFF5C8A))
        drawCircle(Color.White.copy(alpha = 0.8f), r * 0.14f, c + androidx.compose.ui.geometry.Offset(-r * 0.45f, -r * 0.45f))
        drawCircle(Color.White, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
        val a = kotlin.math.sin(tw * Math.PI).toFloat()
        sparkle(c + androidx.compose.ui.geometry.Offset(r * 0.9f, -r * 0.9f), 9f * a + 2f, Ui.gold.copy(alpha = a))
        sparkle(c + androidx.compose.ui.geometry.Offset(-r * 1.0f, r * 0.2f), 6f * (1 - a) + 2f, Color.White.copy(alpha = 1 - a))
    }
}

/** 이번 판에 남은 부활물약 (없으면 표시 안 함). */
@Composable
private fun ReviveCounter(left: Int) {
    if (left <= 0) return
    Spacer(Modifier.width(4.dp))
    Text(
        "💖×$left",
        fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFFE0457B),
        modifier = Modifier
            .background(Color(0x33FF5C8A), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** 🫧 이번 판에 남은 뽁뽁이 (없으면 표시 안 함). */
@Composable
private fun WrapCounter(left: Int) {
    if (left <= 0) return
    Spacer(Modifier.width(4.dp))
    // 🫧 이모지는 옛 기기·글꼴에서 네모로 보일 수 있어 뽁뽁이 알갱이를 직접 그림
    Box(
        Modifier
            .background(Color(0x333BA6FF), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) { WrapIcon(Modifier.size(19.dp)) }
}

/** 🫧 뽁뽁이 그림 (투명 비닐 위 알갱이 3개) */
@Composable
fun WrapIcon(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val r = size.minDimension * 0.25f
        listOf(
            androidx.compose.ui.geometry.Offset(size.width * 0.3f, size.height * 0.33f),
            androidx.compose.ui.geometry.Offset(size.width * 0.72f, size.height * 0.36f),
            androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.72f),
        ).forEach { c ->
            drawCircle(Color(0xFFBFE6FF), r, c)
            drawCircle(Color(0xFF3B8FD9), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(size.minDimension * 0.07f))
            drawCircle(Color.White, r * 0.32f, c + androidx.compose.ui.geometry.Offset(-r * 0.35f, -r * 0.35f))
        }
    }
}

/** 계급표 팝업: 모든 계급과 점수 범위, 내 계급, 다음 계급까지 남은 점수. */
@Composable
private fun RanksDialog(myScore: Int, onDismiss: () -> Unit) {
    // 다이아·핑크다이아는 I·II·III 단계까지 한 줄씩
    val mine = Tier.of(myScore)
    val next = Tier.ALL.getOrNull(mine.index + 1)
    // 열리면 내 계급 줄이 화면 가운데 오도록 한 번만 스크롤 (그다음엔 자유롭게 넘겨 봄)
    val scroll = rememberScrollState()
    var myRowCenter by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(myRowCenter != null) {
        myRowCenter?.let { scroll.scrollTo((it - scroll.viewportSize / 2f).toInt().coerceAtLeast(0)) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("닫기", "Close", zh = "关闭", hi = "बंद करें", es = "Cerrar", fr = "Fermer", ar = "إغلاق", de = "Schließen", pt = "Fechar", ru = "Закрыть", ja = "閉じる", th = "ปิด", vi = "Đóng", id = "Tutup", tw = "關閉"), fontWeight = FontWeight.Bold) } },
        title = { Text(tr("🏅 계급표", "🏅 Ranks", zh = "🏅 等级表", hi = "🏅 रैंक", es = "🏅 Rangos", fr = "🏅 Rangs", ar = "🏅 الرتب", de = "🏅 Ränge", pt = "🏅 Ranks", ru = "🏅 Ранги", ja = "🏅 ランク表", th = "🏅 ระดับ", vi = "🏅 Các hạng", id = "🏅 Pangkat", tw = "🏅 等級表"), fontWeight = FontWeight.Black, fontSize = 24.sp) },
        text = {
            // 계급이 12줄이라 작은 화면에선 길어짐 → 스크롤
            Column(Modifier.verticalScroll(scroll)) {
                // 모든 배지를 같은 글자 크기로: 가장 긴 이름(트리플 핑크다이아…)이 한 줄에 들어가는 크기 (최소 12sp, 그래도 길면 두 줄)
                val measurer = androidx.compose.ui.text.rememberTextMeasurer()
                val dens = androidx.compose.ui.platform.LocalDensity.current
                Tier.ALL.reversed().forEach { r ->
                    val isMine = r == mine
                    val range = when {
                        r.rank == Rank.DIRT -> tr("1000점 이하", "Up to 1000 pts", zh = "1000 分以下", hi = "1000 अंक तक", es = "Hasta 1000 pts", fr = "Jusqu’à 1000 pts", ar = "حتى 1000 نقطة", de = "Bis 1000 Pkt", pt = "Até 1000 pts", ru = "До 1000 очк.", ja = "1000点以下", th = "ไม่เกิน 1000 แต้ม", vi = "Đến 1000 điểm", id = "Hingga 1000 poin", tw = "1000 分以下")
                        r == Tier.ALL.last() -> tr("${r.minScore}점 이상", "${r.minScore}+ pts", zh = "${r.minScore} 分以上", hi = "${r.minScore}+ अंक", es = "${r.minScore}+ pts", fr = "${r.minScore}+ pts", ar = "${r.minScore}+ نقطة", de = "${r.minScore}+ Pkt", pt = "${r.minScore}+ pts", ru = "${r.minScore}+ очк.", ja = "${r.minScore}点以上", th = "${r.minScore}+ แต้ม", vi = "${r.minScore}+ điểm", id = "${r.minScore}+ poin", tw = "${r.minScore} 分以上")
                        else -> tr(
"${r.minScore} ~ ${Tier.ALL[r.index + 1].minScore - 1}점",
"${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} pts",
zh = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} 分", hi = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} अंक", es = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} pts", fr = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} pts", ar = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} نقطة", de = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} Pkt", pt = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} pts", ru = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} очк.", ja = "${r.minScore}〜${Tier.ALL[r.index + 1].minScore - 1}点", th = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} แต้ม", vi = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} điểm", id = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} poin", tw = "${r.minScore} – ${Tier.ALL[r.index + 1].minScore - 1} 分",
)
                    }
                    Column(
                        Modifier
                            .then(
                                // 스크롤하기 전(맨 위)의 위치만 기억
                                if (isMine) Modifier.onGloballyPositioned {
                                    if (myRowCenter == null) myRowCenter = it.positionInParent().y + it.size.height / 2f
                                } else Modifier,
                            )
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .background(
                                if (isMine) Ui.primary.copy(alpha = 0.15f) else Color.Transparent,
                                RoundedCornerShape(14.dp),
                            )
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        // 배지를 한 줄 전체 폭에 두고 점수·보너스는 그 아래에:
                        // 옆에 나란히 두면 긴 이름(Kim cương hồng · Diamante rosa…)이 잘리거나 아이콘만 남음.
                        // 반짝이·빛 고리가 배지 밖으로 퍼지므로 둘레에 여백
                        BoxWithConstraints(
                            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            val avail = with(dens) { (maxWidth - 28.dp - 12.dp).toPx() }
                            val sz = remember(avail) {
                                var size = 18f
                                fun fits(sp: Float) = Tier.ALL.all { t ->
                                    measurer.measure("${t.emoji} ${t.label}", androidx.compose.ui.text.TextStyle(fontSize = sp.sp, fontWeight = FontWeight.Black)).size.width <= avail
                                }
                                while (size > 12f && !fits(size)) size -= 1f
                                size
                            }
                            RankBadge(if (r.rank == Rank.DIRT) 1000 else r.minScore, large = true, fixedSize = sz.sp)
                        }
                        Column(Modifier.fillMaxWidth().padding(start = 4.dp)) {
                            Text(range, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ui.text)
                            Text(
                                if (r.bonusPercent > 0) tr(
"🎁 얻는 점수 +${r.bonusPercent}% 추가",
"🎁 +${r.bonusPercent}% bonus on points earned",
zh = "🎁 获得分数额外 +${r.bonusPercent}%", hi = "🎁 कमाए अंकों पर +${r.bonusPercent}% बोनस", es = "🎁 +${r.bonusPercent}% extra en los puntos ganados", fr = "🎁 +${r.bonusPercent}% de bonus sur les points gagnés", ar = "🎁 مكافأة +${r.bonusPercent}% على النقاط المكتسبة", de = "🎁 +${r.bonusPercent}% Bonus auf gewonnene Punkte", pt = "🎁 +${r.bonusPercent}% de bônus nos pontos ganhos", ru = "🎁 +${r.bonusPercent}% к заработанным очкам", ja = "🎁 獲得点数 +${r.bonusPercent}%", th = "🎁 โบนัส +${r.bonusPercent}% จากแต้มที่ได้", vi = "🎁 Thưởng +${r.bonusPercent}% điểm kiếm được", id = "🎁 Bonus +${r.bonusPercent}% dari poin yang didapat", tw = "🎁 獲得分數額外 +${r.bonusPercent}%",
) else tr("보너스 없음", "No bonus", zh = "无奖励", hi = "कोई बोनस नहीं", es = "Sin bonus", fr = "Pas de bonus", ar = "بلا مكافأة", de = "Kein Bonus", pt = "Sem bônus", ru = "Без бонуса", ja = "ボーナスなし", th = "ไม่มีโบนัส", vi = "Không có thưởng", id = "Tanpa bonus", tw = "無獎勵"),
                                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                color = if (r.bonusPercent > 0) Color(0xFFD08A00) else Ui.text.copy(alpha = 0.5f),
                            )
                            if (isMine) Text(tr("👈 지금 내 계급", "👈 Your rank", zh = "👈 你的等级", hi = "👈 आपकी रैंक", es = "👈 Tu rango", fr = "👈 Ton rang", ar = "👈 رتبتك", de = "👈 Dein Rang", pt = "👈 Seu rank", ru = "👈 Ваш ранг", ja = "👈 今のランク", th = "👈 ระดับของคุณ", vi = "👈 Hạng của bạn", id = "👈 Pangkatmu", tw = "👈 你的等級"), fontSize = 12.sp, fontWeight = FontWeight.Black, color = Ui.primaryDark)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (next != null) {
                        tr(
"내 점수 ${myScore}점 · ${next.label}까지 ${next.minScore - myScore}점 남았어요!",
"Your score ${myScore} · ${next.minScore - myScore} pts to ${next.label}!",
zh = "我的分数 ${myScore} · 距离${next.label}还差 ${next.minScore - myScore} 分！", hi = "आपका स्कोर ${myScore} · ${next.label} तक ${next.minScore - myScore} अंक बाकी!", es = "Tu puntuación ${myScore} · ¡faltan ${next.minScore - myScore} pts para ${next.label}!", fr = "Ton score ${myScore} · encore ${next.minScore - myScore} pts avant ${next.label} !", ar = "نقاطك ${myScore} · تبقّى ${next.minScore - myScore} نقطة للوصول إلى ${next.label}!", de = "Dein Stand ${myScore} · noch ${next.minScore - myScore} Pkt bis ${next.label}!", pt = "Sua pontuação ${myScore} · faltam ${next.minScore - myScore} pts para ${next.label}!", ru = "Ваш счёт ${myScore} · до ранга ${next.label} ещё ${next.minScore - myScore} очк.!", ja = "スコア ${myScore} · ${next.label}まであと${next.minScore - myScore}点！", th = "คะแนน ${myScore} · อีก ${next.minScore - myScore} แต้มถึง ${next.label}!", vi = "Điểm ${myScore} · còn ${next.minScore - myScore} điểm tới ${next.label}!", id = "Skormu ${myScore} · ${next.minScore - myScore} poin lagi ke ${next.label}!", tw = "我的分數 ${myScore} · 距離${next.label}還差 ${next.minScore - myScore} 分！",
)
                    } else {
                        tr("내 점수 ${myScore}점 · 최고 계급이에요! 💎", "Your score ${myScore} · Top rank! 💎", zh = "我的分数 ${myScore} · 已是最高等级！💎", hi = "आपका स्कोर ${myScore} · सबसे ऊँची रैंक! 💎", es = "Tu puntuación ${myScore} · ¡rango máximo! 💎", fr = "Ton score ${myScore} · rang maximum ! 💎", ar = "نقاطك ${myScore} · أعلى رتبة! 💎", de = "Dein Stand ${myScore} · höchster Rang! 💎", pt = "Sua pontuação ${myScore} · rank máximo! 💎", ru = "Ваш счёт ${myScore} · высший ранг! 💎", ja = "スコア ${myScore} · 最高ランク！💎", th = "คะแนน ${myScore} · ระดับสูงสุด! 💎", vi = "Điểm ${myScore} · Hạng cao nhất! 💎", id = "Skormu ${myScore} · Pangkat tertinggi! 💎", tw = "我的分數 ${myScore} · 已是最高等級！💎")
                    },
                    fontWeight = FontWeight.Black, fontSize = 15.sp, color = Ui.accent,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(
"🎁 계급 보너스: 이겨서 얻는 점수(랜덤 매칭·AI 대전)에 계급만큼 점수를 더 받아요. ",
"🎁 Rank bonus: wins (random match & AI battle) earn extra points based on your rank. ",
zh = "🎁 等级奖励：获胜（随机匹配和 AI 对战）时根据等级额外加分。", hi = "🎁 रैंक बोनस: जीत (रैंडम मैच और AI मुकाबला) पर रैंक के हिसाब से अतिरिक्त अंक मिलते हैं। ", es = "🎁 Bonus de rango: las victorias (partida aleatoria y contra IA) dan puntos extra según tu rango. ", fr = "🎁 Bonus de rang : les victoires (match aléatoire et IA) rapportent des points en plus selon ton rang. ", ar = "🎁 مكافأة الرتبة: الانتصارات (المباراة العشوائية ومعارك الذكاء الاصطناعي) تمنح نقاطًا إضافية حسب رتبتك. ", de = "🎁 Rangbonus: Siege (Zufallsmatch und KI-Duell) bringen je nach Rang Extrapunkte. ", pt = "🎁 Bônus de rank: vitórias (partida aleatória e contra IA) dão pontos extras conforme seu rank. ", ru = "🎁 Бонус ранга: за победы (случайный матч и бой с ИИ) дают дополнительные очки в зависимости от ранга. ", ja = "🎁 ランクボーナス：勝利（ランダムマッチ・AI対戦）でランクに応じて点数が増えます。", th = "🎁 โบนัสระดับ: ชนะ (จับคู่สุ่มและแข่ง AI) ได้แต้มเพิ่มตามระดับ ", vi = "🎁 Thưởng hạng: thắng (trận ngẫu nhiên & đấu AI) được thêm điểm theo hạng. ", id = "🎁 Bonus pangkat: menang (laga acak & laga AI) dapat poin ekstra sesuai pangkat. ", tw = "🎁 等級獎勵：獲勝（隨機配對和 AI 對戰）時根據等級額外加分。",
) +
                        tr(
                        "예) 다이아가 랜덤 매칭에서 이기면 30점 + 30%(9점) = 39점",
                        "e.g. a Diamond player winning a random match gets 30 + 30% (9) = 39 pts",
                        zh = "例：钻石玩家赢得随机匹配可得 30 + 30%（9）= 39 分",
                        hi = "उदा. डायमंड खिलाड़ी रैंडम मैच जीतने पर 30 + 30% (9) = 39 अंक पाता है",
                        es = "p. ej. un jugador Diamante que gana una partida aleatoria recibe 30 + 30% (9) = 39 pts",
                        fr = "ex. un joueur Diamant qui gagne un match aléatoire reçoit 30 + 30 % (9) = 39 pts",
                        ar = "مثال: لاعب الماس الفائز في مباراة عشوائية يحصل على 30 + 30% (9) = 39 نقطة",
                        de = "z. B. bekommt ein Diamant-Spieler für einen Zufallsmatch-Sieg 30 + 30 % (9) = 39 Pkt",
                        pt = "ex.: um jogador Diamante que vence uma partida aleatória ganha 30 + 30% (9) = 39 pts",
                        ru = "напр., игрок ранга Алмаз за победу в случайном матче получает 30 + 30% (9) = 39 очк.",
                        ja = "例：ダイヤがランダムマッチで勝つと 30 + 30%（9）= 39点", th = "เช่น ผู้เล่นระดับเพชรชนะจับคู่สุ่มได้ 30 + 30% (9) = 39 แต้ม", vi = "VD: người hạng Kim cương thắng trận ngẫu nhiên được 30 + 30% (9) = 39 điểm", id = "mis. pemain Berlian menang laga acak dapat 30 + 30% (9) = 39 poin", tw = "例：鑽石玩家贏得隨機配對可得 30 + 30%（9）= 39 分",
                    ),
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ui.text,
                    lineHeight = 19.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x22FFC94D), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(
"높은 계급일수록 배지가 더 반짝여요 ✨",
"Higher ranks get sparklier badges ✨",
zh = "等级越高，徽章越闪亮 ✨", hi = "रैंक जितनी ऊँची, बैज उतना चमकीला ✨", es = "Cuanto más alto el rango, más brilla la insignia ✨", fr = "Plus le rang est haut, plus le badge brille ✨", ar = "كلما ارتفعت الرتبة لمعت الشارة أكثر ✨", de = "Je höher der Rang, desto mehr funkelt das Abzeichen ✨", pt = "Quanto maior o rank, mais o emblema brilha ✨", ru = "Чем выше ранг, тем ярче значок ✨", ja = "ランクが高いほどバッジがキラキラ ✨", th = "ระดับสูงขึ้น ตราก็ยิ่งวิบวับ ✨", vi = "Hạng càng cao, huy hiệu càng lấp lánh ✨", id = "Pangkat makin tinggi, lencana makin berkilau ✨", tw = "等級越高，徽章越閃亮 ✨",
),
                    fontSize = 12.sp, color = Ui.text.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

/** 로비 왼쪽 위의 작은 언어 선택 메뉴 (🌐 한국어 / English). */
@Composable
private fun LanguageMenu(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Text(
            "🌐 ${Lang.current.chip} ▾",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Ui.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.7f))
                .clickable { open = true }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Lang.Code.entries.forEach { code ->
                DropdownMenuItem(
                    text = {
                        Text(
                            (if (code == Lang.current) "✓ " else "   ") + code.label,
                            fontWeight = if (code == Lang.current) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        Lang.set(context, code)
                        open = false
                    },
                )
            }
        }
    }
}

/** 친구 초대 카드: 내 추천 코드 공유 + 친구 코드 입력. */
/** 로비: 🎁 스타터팩 (×3 부스터 3개 + 💖 부활물약 3개, 구글 계정당 한 번). 받으면 사라짐 */
@Composable
private fun StarterPackCard(vm: AppViewModel, busy: Boolean) {
    val t = rememberInfiniteTransition(label = "starter")
    val wiggle by t.animateFloat(-6f, 6f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "wiggle")
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFFFFE082), Color(0xFFFFB3D6), Color(0xFFC8B6FF))), RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🎁", fontSize = 38.sp, modifier = Modifier.graphicsLayer { rotationZ = wiggle })
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tr("스타터팩 무료!", "Free starter pack!", zh = "免费新手礼包！", hi = "मुफ़्त स्टार्टर पैक!", es = "¡Pack de inicio gratis!", fr = "Pack de départ gratuit !", ar = "حزمة بداية مجانية!", de = "Gratis-Starterpaket!", pt = "Pacote inicial grátis!", ru = "Бесплатный стартовый набор!", ja = "スターターパック無料！", th = "แพ็กเริ่มต้นฟรี!", vi = "Gói khởi đầu miễn phí!", id = "Paket awal gratis!", tw = "免費新手禮包！"),
                    fontWeight = FontWeight.Black, fontSize = 17.sp, color = Ui.text,
                )
                Text(
                    tr("🚀 ×3 부스터 3개 + 💖 부활물약 3개 (계정당 한 번)", "🚀 3 × ×3 boosters + 💖 3 revive potions (once per account)",
                        zh = "🚀 ×3 加成 3 个 + 💖 复活药水 3 瓶（每个账号一次）", hi = "🚀 3 ×3 बूस्टर + 💖 3 रिवाइव पोशन (एक खाते में एक बार)",
                        es = "🚀 3 potenciadores ×3 + 💖 3 pociones de revivir (una vez por cuenta)", fr = "🚀 3 boosts ×3 + 💖 3 potions de résurrection (une fois par compte)",
                        ar = "🚀 3 معززات ×3 + 💖 3 جرعات إحياء (مرة لكل حساب)", de = "🚀 3 ×3-Booster + 💖 3 Wiederbelebungstränke (einmal pro Konto)",
                        pt = "🚀 3 boosters ×3 + 💖 3 poções de reviver (uma vez por conta)", ru = "🚀 3 бустера ×3 + 💖 3 зелья оживления (один раз на аккаунт)",
                        ja = "🚀 ×3ブースター3個 + 💖 復活薬3個（アカウントごとに1回）", th = "🚀 บูสเตอร์ x3 จำนวน 3 อัน + 💖 ยาชุบชีวิต 3 ขวด (บัญชีละครั้ง)", vi = "🚀 3 booster x3 + 💖 3 thuốc hồi sinh (mỗi tài khoản một lần)", id = "🚀 3 booster x3 + 💖 3 ramuan hidup (sekali per akun)", tw = "🚀 ×3 加成 3 個 + 💖 復活藥水 3 瓶（每個帳號一次）"),
                    fontSize = 12.sp, color = Ui.text.copy(alpha = 0.8f), lineHeight = 16.sp,
                )
                Text(tr("🫧 뽁뽁이(방어막) 3개도 함께!", "🫧 Plus 3 bubble wraps (shields)!", zh = "🫧 还有 3 个泡泡膜（护盾）！", hi = "🫧 साथ में 3 बबल रैप (ढाल)!", es = "🫧 ¡Y 3 plásticos de burbujas (escudos)!", fr = "🫧 Et 3 papiers bulle (boucliers) !", ar = "🫧 ومعها 3 أغلفة فقاعات (دروع)!", de = "🫧 Dazu 3 Luftpolsterfolien (Schilde)!", pt = "🫧 E 3 plásticos-bolha (escudos)!", ru = "🫧 И ещё 3 пупырки (щиты)!", ja = "🫧 プチプチ（シールド）3個も！", th = "🫧 แถมบับเบิ้ลกันกระแทก (โล่) 3 อัน!", vi = "🫧 Kèm 3 màng bong bóng (khiên)!", id = "🫧 Plus 3 bubble wrap (perisai)!", tw = "🫧 還有 3 個泡泡紙（護盾）！"), fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF3A7BD5), lineHeight = 16.sp)
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = vm::claimStarterPack,
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
            ) {
                Text(tr("받기", "Claim", zh = "领取", hi = "लें", es = "Recibir", fr = "Prendre", ar = "استلم", de = "Holen", pt = "Pegar", ru = "Забрать", ja = "受け取る", th = "รับ", vi = "Nhận", id = "Ambil", tw = "領取"), fontWeight = FontWeight.Black)
            }
        }
    }
}

/** 로비: 📅 출석 체크(7일 주기) + 🎯 오늘의 미션 3개 */
@Composable
private fun DailyCard(vm: AppViewModel, p: com.bubble.game.data.Profile, busy: Boolean) {
    val today = OnlineRepository.today()
    val yesterday = OnlineRepository.today(System.currentTimeMillis() - 86_400_000L)
    val checkedToday = p.checkinDay == today
    val streak = if (checkedToday || p.checkinDay == yesterday) p.checkinStreak else 0
    // 오늘 받으면 며칠째인지
    val nextDay = if (checkedToday) null else (streak % 7) + 1
    val clock = saleClock()
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("📅 출석 체크", "📅 Daily check-in", zh = "📅 每日签到", hi = "📅 रोज़ की हाज़िरी", es = "📅 Asistencia diaria", fr = "📅 Présence du jour", ar = "📅 تسجيل الحضور", de = "📅 Täglicher Check-in", pt = "📅 Presença diária", ru = "📅 Ежедневный вход", ja = "📅 出席チェック", th = "📅 เช็กอินรายวัน", vi = "📅 Điểm danh hằng ngày", id = "📅 Absen harian", tw = "📅 每日簽到"),
                fontWeight = FontWeight.Black, color = Ui.text, modifier = Modifier.weight(1f))
            Button(
                onClick = vm::claimDaily,
                enabled = !busy && nextDay != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    if (nextDay == null) tr("✅ 내일 또!", "✅ See you tomorrow!", zh = "✅ 明天见！", es = "✅ ¡Hasta mañana!", fr = "✅ À demain !", de = "✅ Bis morgen!", pt = "✅ Até amanhã!", ru = "✅ До завтра!", ja = "✅ また明日！", th = "✅ พรุ่งนี้เจอกัน!", vi = "✅ Mai gặp lại!", id = "✅ Sampai besok!", hi = "✅ कल मिलते हैं!", ar = "✅ نراك غدًا!", tw = "✅ 明天見！")
                    else tr("받기 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", "Claim 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", zh = "领取 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", es = "Recoger 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", fr = "Prendre 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", de = "Holen 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", pt = "Pegar 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", ru = "Забрать 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", ja = "受け取る 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", th = "รับ 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", vi = "Nhận 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", id = "Ambil 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", hi = "💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]} लें", ar = "استلم 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}", tw = "領取 💰+${OnlineRepository.CHECKIN_COINS[nextDay - 1]}"),
                    fontWeight = FontWeight.Bold, fontSize = 13.sp,
                )
            }
        }
        // 🕛 하루 기준(서버는 한국 0시)을 내 폰 시간으로
        val dayEnd = LocalClock.nextDay(clock)
        Text(
            LimitedText.dayReset(LocalClock.time(dayEnd), LocalClock.left(dayEnd - clock)),
            fontSize = 11.sp, color = Ui.text.copy(alpha = 0.65f), lineHeight = 15.sp, modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OnlineRepository.CHECKIN_COINS.forEachIndexed { i, coins ->
                val d = i + 1
                val done = d <= streak
                val isNext = d == nextDay
                Column(
                    Modifier
                        .weight(1f)
                        .background(
                            when {
                                done -> Ui.primary.copy(alpha = 0.25f)
                                isNext -> Ui.gold.copy(alpha = 0.35f)
                                else -> Ui.text.copy(alpha = 0.06f)
                            },
                            RoundedCornerShape(10.dp),
                        )
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(tr("${d}일", "D$d", zh = "第${d}天", ja = "${d}日目", th = "D${d}", vi = "N${d}", id = "H${d}", hi = "D${d}", ar = "ي${d}", es = "D${d}", fr = "J${d}", de = "T${d}", pt = "D${d}", ru = "Д${d}", tw = "第${d}天"), fontSize = 10.sp, color = Ui.text.copy(alpha = 0.7f), maxLines = 1)
                    Text(if (done) "✅" else if (d == 7) "💖" else "💰", fontSize = 14.sp)
                    Text("$coins", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Ui.text, maxLines = 1)
                }
            }
        }
        Text(
            tr("하루라도 빠지면 1일부터 다시 시작해요 · 7일째는 💖 부활물약도!", "Miss a day and it restarts at day 1 · Day 7 adds a 💖 potion!",
                zh = "中断一天就从第 1 天重新开始 · 第 7 天还送 💖 复活药水！", es = "Si fallas un día, vuelves al día 1 · ¡El día 7 trae una 💖 poción!",
                fr = "Un jour manqué et tout recommence au jour 1 · Le jour 7 donne une 💖 potion !", de = "Ein Tag verpasst – zurück zu Tag 1 · Tag 7 gibt einen 💖 Trank!",
                pt = "Perdeu um dia, volta ao dia 1 · O dia 7 dá uma 💖 poção!", ru = "Пропустите день — начнёте с 1-го · На 7-й день ещё 💖 зелье!",
                ja = "1日でも休むと1日目から · 7日目は 💖 復活薬も！", th = "ขาดวันเดียวจะเริ่มวันที่ 1 ใหม่ · วันที่ 7 ได้ 💖 ยาด้วย!", vi = "Bỏ một ngày là về lại ngày 1 · Ngày 7 thêm 💖 thuốc!", id = "Bolos sehari, mulai lagi dari hari 1 · Hari 7 dapat 💖 ramuan!", hi = "एक दिन छूटा तो दिन 1 से फिर शुरू · दिन 7 पर 💖 पोशन भी!", ar = "إذا فاتك يوم تبدأ من اليوم 1 · اليوم 7 يضيف 💖 جرعة!", tw = "中斷一天就從第 1 天重新開始 · 第 7 天還送 💖 復活藥水！"),
            fontSize = 11.sp, color = Ui.text.copy(alpha = 0.6f), modifier = Modifier.padding(top = 4.dp),
        )

        Spacer(Modifier.height(12.dp))
        Text(tr("🎯 오늘의 미션", "🎯 Today's missions", zh = "🎯 今日任务", hi = "🎯 आज के मिशन", es = "🎯 Misiones de hoy", fr = "🎯 Missions du jour", ar = "🎯 مهام اليوم", de = "🎯 Heutige Missionen", pt = "🎯 Missões de hoje", ru = "🎯 Задания дня", ja = "🎯 今日のミッション", th = "🎯 ภารกิจวันนี้", vi = "🎯 Nhiệm vụ hôm nay", id = "🎯 Misi hari ini", tw = "🎯 今日任務"),
            fontWeight = FontWeight.Black, color = Ui.text)
        val sameDay = p.missionDay == today
        val missions = listOf(
            Triple("PLAY3", tr("아무 대전 3판 하기", "Play 3 battles", zh = "进行 3 场对战", hi = "3 मुकाबले खेलें", es = "Juega 3 batallas", fr = "Joue 3 combats", ar = "العب 3 معارك", de = "Spiele 3 Duelle", pt = "Jogue 3 batalhas", ru = "Сыграйте 3 боя", ja = "対戦を3回する", th = "เล่น 3 เกม", vi = "Chơi 3 trận", id = "Main 3 laga", tw = "進行 3 場對戰"), Triple(if (sameDay) p.mPlay else 0, 3, 20)),
            Triple("WIN2", tr("2판 이기기", "Win 2 battles", zh = "赢 2 场", hi = "2 मुकाबले जीतें", es = "Gana 2 batallas", fr = "Gagne 2 combats", ar = "اربح معركتين", de = "Gewinne 2 Duelle", pt = "Vença 2 batalhas", ru = "Выиграйте 2 боя", ja = "2回勝つ", th = "ชนะ 2 เกม", vi = "Thắng 2 trận", id = "Menang 2 laga", tw = "贏 2 場"), Triple(if (sameDay) p.mWin else 0, 2, 30)),
            Triple("RANDOM1", tr("랜덤 매칭 1판 하기", "Play 1 random match", zh = "进行 1 场随机匹配", hi = "1 रैंडम मैच खेलें", es = "Juega 1 partida aleatoria", fr = "Joue 1 match aléatoire", ar = "العب مباراة عشوائية واحدة", de = "Spiele 1 Zufallsmatch", pt = "Jogue 1 partida aleatória", ru = "Сыграйте 1 случайный матч", ja = "ランダムマッチを1回する", th = "เล่นจับคู่สุ่ม 1 เกม", vi = "Chơi 1 trận ngẫu nhiên", id = "Main 1 laga acak", tw = "進行 1 場隨機配對"), Triple(if (sameDay) p.mRandom else 0, 1, 20)),
            Triple("GIFT3", tr("친구 3명에게 ${OnlineRepository.GIFT_POINTS}점 선물하기", "Gift ${OnlineRepository.GIFT_POINTS} pts to 3 friends", zh = "给 3 位好友各送 ${OnlineRepository.GIFT_POINTS} 分", es = "Regala ${OnlineRepository.GIFT_POINTS} pts a 3 amigos", ja = "友だち3人に${OnlineRepository.GIFT_POINTS}点プレゼント", th = "ให้ ${OnlineRepository.GIFT_POINTS} แต้มแก่เพื่อน 3 คน", vi = "Tặng ${OnlineRepository.GIFT_POINTS} điểm cho 3 bạn", id = "Beri ${OnlineRepository.GIFT_POINTS} poin ke 3 teman", hi = "3 दोस्तों को ${OnlineRepository.GIFT_POINTS} अंक तोहफ़ा दें", ar = "أهدِ ${OnlineRepository.GIFT_POINTS} نقطة لـ 3 أصدقاء", fr = "Offre ${OnlineRepository.GIFT_POINTS} pts à 3 amis", de = "Schenke 3 Freunden ${OnlineRepository.GIFT_POINTS} Pkt", pt = "Dê ${OnlineRepository.GIFT_POINTS} pts para 3 amigos", ru = "Подарите ${OnlineRepository.GIFT_POINTS} очк. 3 друзьям", tw = "給 3 位好友各送 ${OnlineRepository.GIFT_POINTS} 分"), Triple(if (sameDay) p.mGift else 0, 3, 20)),
        ).let { all ->
            // 4가지 중 오늘 나오는 3가지 (사람마다·날마다 다름, 서버와 같은 식)
            val todays = OnlineRepository.dailyMissions(p.uid, today)
            all.filter { it.first in todays }
        }
        missions.forEach { (id, label, prog) ->
            val (now, goal, coins) = prog
            val claimed = sameDay && id in p.mClaimed
            val ready = now >= goal && !claimed
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ui.text)
                    Text("${now.coerceAtMost(goal)}/$goal · 💰 +$coins", fontSize = 12.sp, color = Ui.text.copy(alpha = 0.65f))
                }
                if (claimed) {
                    Text("✅", fontSize = 18.sp)
                } else {
                    Button(
                        onClick = { vm.claimMission(id, label) },
                        enabled = !busy && ready,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) { Text(tr("받기", "Claim", zh = "领取", hi = "लें", es = "Recoger", fr = "Prendre", ar = "استلام", de = "Holen", pt = "Pegar", ru = "Забрать", ja = "受け取る", th = "รับ", vi = "Nhận", id = "Ambil", tw = "領取"), fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
        // 🎉 3개 모두 받으면 보너스
        val allDone = sameDay && missions.all { it.first in p.mClaimed }
        Text(
            if (allDone) tr("🎉 오늘의 미션 완료! 보너스 +${OnlineRepository.MISSION_ALL_BONUS}점 받았어요", "🎉 All done! You got the +${OnlineRepository.MISSION_ALL_BONUS} pts bonus",
                zh = "🎉 全部完成！已获得 +${OnlineRepository.MISSION_ALL_BONUS} 分奖励", es = "🎉 ¡Todo hecho! Ganaste el bono de +${OnlineRepository.MISSION_ALL_BONUS} pts", ja = "🎉 全部達成！ボーナス +${OnlineRepository.MISSION_ALL_BONUS}点ゲット", th = "🎉 ครบแล้ว! ได้โบนัส +${OnlineRepository.MISSION_ALL_BONUS} แต้ม", vi = "🎉 Xong hết! Bạn nhận thưởng +${OnlineRepository.MISSION_ALL_BONUS} điểm", id = "🎉 Selesai! Kamu dapat bonus +${OnlineRepository.MISSION_ALL_BONUS} poin", hi = "🎉 सब पूरा! आपको +${OnlineRepository.MISSION_ALL_BONUS} अंक बोनस मिला", ar = "🎉 أنجزت كل شيء! حصلت على مكافأة +${OnlineRepository.MISSION_ALL_BONUS} نقطة", fr = "🎉 Tout est fait ! Tu as reçu le bonus de +${OnlineRepository.MISSION_ALL_BONUS} pts", de = "🎉 Alles geschafft! Du hast den Bonus von +${OnlineRepository.MISSION_ALL_BONUS} Pkt bekommen", pt = "🎉 Tudo feito! Você ganhou o bônus de +${OnlineRepository.MISSION_ALL_BONUS} pts", ru = "🎉 Всё готово! Вы получили бонус +${OnlineRepository.MISSION_ALL_BONUS} очк.", tw = "🎉 全部完成！已獲得 +${OnlineRepository.MISSION_ALL_BONUS} 分獎勵")
            else tr("🎁 3개 모두 받으면 보너스 +${OnlineRepository.MISSION_ALL_BONUS}점", "🎁 Claim all 3 for a +${OnlineRepository.MISSION_ALL_BONUS} pts bonus",
                zh = "🎁 3 个全部领取可额外 +${OnlineRepository.MISSION_ALL_BONUS} 分", es = "🎁 Reclama las 3 para un bono de +${OnlineRepository.MISSION_ALL_BONUS} pts", ja = "🎁 3つ全部受け取るとボーナス +${OnlineRepository.MISSION_ALL_BONUS}点", th = "🎁 รับครบ 3 อย่างได้โบนัส +${OnlineRepository.MISSION_ALL_BONUS} แต้ม", vi = "🎁 Nhận đủ cả 3 để được thưởng +${OnlineRepository.MISSION_ALL_BONUS} điểm", id = "🎁 Ambil ketiganya untuk bonus +${OnlineRepository.MISSION_ALL_BONUS} poin", hi = "🎁 तीनों लें और पाएँ +${OnlineRepository.MISSION_ALL_BONUS} अंक बोनस", ar = "🎁 استلم الثلاث لتحصل على مكافأة +${OnlineRepository.MISSION_ALL_BONUS} نقطة", fr = "🎁 Récupère les 3 pour un bonus de +${OnlineRepository.MISSION_ALL_BONUS} pts", de = "🎁 Hol dir alle 3 für +${OnlineRepository.MISSION_ALL_BONUS} Pkt Bonus", pt = "🎁 Resgate as 3 para ganhar bônus de +${OnlineRepository.MISSION_ALL_BONUS} pts", ru = "🎁 Заберите все 3 — бонус +${OnlineRepository.MISSION_ALL_BONUS} очк.", tw = "🎁 3 個全部領取可額外 +${OnlineRepository.MISSION_ALL_BONUS} 分"),
            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (allDone) Ui.accent else Ui.primaryDark, modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            LimitedText.missionReset(LocalClock.time(LocalClock.nextDay(System.currentTimeMillis()))),
            fontSize = 11.sp, color = Ui.text.copy(alpha = 0.6f), modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun InviteCard(vm: AppViewModel, p: com.bubble.game.data.Profile, busy: Boolean) {
    val context = LocalContext.current
    LaunchedEffect(p.uid) { vm.loadReferralCode() }
    var input by remember { mutableStateOf("") }
    SoftCard {
        Text(
            tr("🎁 친구 초대", "🎁 Invite friends", zh = "🎁 邀请好友", hi = "🎁 दोस्तों को बुलाएँ", es = "🎁 Invita a tus amigos",
                fr = "🎁 Invite tes amis", ar = "🎁 ادعُ أصدقاءك", de = "🎁 Freunde einladen", pt = "🎁 Convide amigos",
                ru = "🎁 Пригласить друзей", ja = "🎁 友だち招待", th = "🎁 ชวนเพื่อน", vi = "🎁 Mời bạn bè", id = "🎁 Undang teman", tw = "🎁 邀請好友"),
            fontWeight = FontWeight.Bold, color = Ui.text,
        )
        Text(
            tr(
                "친구가 내 코드를 입력하면 나도 친구도 +30점!", "When a friend enters your code, you both get +30 pts!",
                zh = "好友输入你的邀请码，你们俩都得 +30 分！", hi = "दोस्त आपका कोड डाले तो आप दोनों को +30 अंक!", es = "¡Cuando un amigo use tu código, ambos ganan +30 pts!", fr = "Quand un ami entre ton code, vous gagnez tous les deux +30 pts !", ar = "عندما يُدخل صديقك رمزك يحصل كلاكما على +30 نقطة!", de = "Gibt ein Freund deinen Code ein, bekommt ihr beide +30 Pkt!", pt = "Quando um amigo usar seu código, vocês dois ganham +30 pts!", ru = "Когда друг введёт ваш код, вы оба получите +30 очк.!", ja = "友だちが自分のコードを入力すると、2人とも +30点！", th = "เมื่อเพื่อนใส่รหัสของคุณ ได้ +30 แต้มทั้งคู่!", vi = "Khi bạn bè nhập mã của bạn, cả hai được +30 điểm!", id = "Saat teman memasukkan kodemu, kalian sama-sama dapat +30 poin!", tw = "好友輸入你的邀請碼，你們倆都得 +30 分！",
            ),
            fontSize = 13.sp, color = Ui.text.copy(alpha = 0.75f),
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                p.refCode ?: "······",
                fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ui.primaryDark, letterSpacing = 3.sp,
                modifier = Modifier
                    .background(Ui.bgTop, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    val code = p.refCode ?: return@Button
                    val link = Invite.link(code)
                    val msg = tr(
                        "Bubble 냥햄대전에서 같이 놀자! 🐱🐹\n추천 코드: $code\n$link",
                        "Play Bubble: Cats vs Hamsters with me! 🐱🐹\nMy referral code: $code\n$link",
                        zh = "来和我一起玩 Bubble 猫咪大战仓鼠吧！🐱🐹\n邀请码：$code\n$link",
                        hi = "मेरे साथ Bubble खेलो! 🐱🐹\nमेरा रेफ़रल कोड: $code\n$link",
                        es = "¡Juega conmigo a Bubble: Gatos vs Hámsteres! 🐱🐹\nMi código: $code\n$link",
                        fr = "Viens jouer à Bubble : Chats contre Hamsters avec moi ! 🐱🐹\nMon code : $code\n$link",
                        ar = "العب معي Bubble: قطط ضد هامستر! 🐱🐹\nرمز الدعوة: $code\n$link",
                        de = "Spiel mit mir Bubble: Katzen gegen Hamster! 🐱🐹\nMein Code: $code\n$link",
                        pt = "Jogue Bubble: Gatos vs Hamsters comigo! 🐱🐹\nMeu código: $code\n$link",
                        ru = "Сыграй со мной в Bubble: котики против хомяков! 🐱🐹\nМой код: $code\n$link",
                        ja = "一緒に Bubble ネコ vs ハムスター で遊ぼう！🐱🐹\n招待コード：$code\n$link", th = "มาเล่น Bubble: แมว vs แฮมสเตอร์ กับฉัน! 🐱🐹\nรหัสแนะนำของฉัน: ${code}\n${link}", vi = "Chơi Bubble: Mèo vs Hamster với mình nhé! 🐱🐹\nMã giới thiệu của mình: ${code}\n${link}", id = "Main Bubble: Kucing vs Hamster bareng aku! 🐱🐹\nKode referalku: ${code}\n${link}", tw = "來和我一起玩 Bubble 貓咪大戰倉鼠吧！🐱🐹\n邀請碼：${code}\n${link}",
                    )
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, msg)
                    }
                    context.startActivity(android.content.Intent.createChooser(send, null))
                    com.bubble.game.analytics.Track.share("referral")
                },
                enabled = p.refCode != null,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ui.accent),
            ) {
                Text(tr("공유하기", "Share", zh = "分享", hi = "शेयर करें", es = "Compartir", fr = "Partager", ar = "مشاركة",
                    de = "Teilen", pt = "Compartilhar", ru = "Поделиться", ja = "共有", th = "แชร์", vi = "Chia sẻ", id = "Bagikan", tw = "分享"), fontWeight = FontWeight.Bold)
            }
        }
        // 초대 링크 복사
        p.refCode?.let { code ->
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            var copied by remember { mutableStateOf(false) }
            TextButton(onClick = {
                clipboard.setText(androidx.compose.ui.text.AnnotatedString(Invite.link(code)))
                copied = true
            }) {
                Text(
                    if (copied) {
                        tr("✅ 링크를 복사했어요", "✅ Link copied", zh = "✅ 链接已复制", hi = "✅ लिंक कॉपी हो गया", es = "✅ Enlace copiado",
                            fr = "✅ Lien copié", ar = "✅ تم نسخ الرابط", de = "✅ Link kopiert", pt = "✅ Link copiado",
                            ru = "✅ Ссылка скопирована", ja = "✅ リンクをコピーしました", th = "✅ คัดลอกลิงก์แล้ว", vi = "✅ Đã sao chép link", id = "✅ Link disalin", tw = "✅ 連結已複製")
                    } else {
                        tr("🔗 초대 링크 복사", "🔗 Copy invite link", zh = "🔗 复制邀请链接", hi = "🔗 इनवाइट लिंक कॉपी करें",
                            es = "🔗 Copiar enlace de invitación", fr = "🔗 Copier le lien d’invitation", ar = "🔗 نسخ رابط الدعوة",
                            de = "🔗 Einladungslink kopieren", pt = "🔗 Copiar link de convite", ru = "🔗 Скопировать ссылку",
                            ja = "🔗 招待リンクをコピー", th = "🔗 คัดลอกลิงก์เชิญ", vi = "🔗 Sao chép link mời", id = "🔗 Salin link undangan", tw = "🔗 複製邀請連結")
                    },
                    color = Ui.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                )
            }
        }
        if (p.referrals > 0) {
            Text(
                tr("초대한 친구 ${p.referrals}명", "Friends invited: ${p.referrals}", zh = "已邀请好友：${p.referrals}",
                    hi = "बुलाए गए दोस्त: ${p.referrals}", es = "Amigos invitados: ${p.referrals}", fr = "Amis invités : ${p.referrals}",
                    ar = "الأصدقاء المدعوون: ${p.referrals}", de = "Eingeladene Freunde: ${p.referrals}",
                    pt = "Amigos convidados: ${p.referrals}", ru = "Приглашено друзей: ${p.referrals}", ja = "招待した友だち：${p.referrals}人", th = "ชวนเพื่อนแล้ว: ${p.referrals}", vi = "Đã mời: ${p.referrals} bạn", id = "Teman diundang: ${p.referrals}", tw = "已邀請好友：${p.referrals}"),
                fontSize = 12.sp, color = Ui.accent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (!p.referred) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) },
                    singleLine = true,
                    label = {
                        Text(tr("친구 코드 입력", "Friend's code", zh = "好友的邀请码", hi = "दोस्त का कोड", es = "Código de un amigo",
                            fr = "Code d’un ami", ar = "رمز صديق", de = "Code eines Freundes", pt = "Código de um amigo",
                            ru = "Код друга", ja = "友だちのコード", th = "รหัสเพื่อน", vi = "Mã của bạn bè", id = "Kode teman", tw = "好友的邀請碼"), fontSize = 12.sp)
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { vm.redeemReferral(input); input = "" },
                    enabled = input.length == 6 && !busy,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(tr("확인", "Apply", zh = "确认", hi = "लागू करें", es = "Aplicar", fr = "Valider", ar = "تطبيق",
                        de = "Einlösen", pt = "Aplicar", ru = "Ввести", ja = "決定", th = "ใช้", vi = "Áp dụng", id = "Pakai", tw = "確認"), color = Ui.accent)
                }
            }
        }
    }
}


/** 스킨 상점 설명 (효과가 있는 캐릭터는 조건을 숫자 그대로) */
private fun skinDesc(a: Animal, p: com.bubble.game.data.Profile): String = when (a) {
    Animal.LUCKY_CAT -> luckyDesc(p)
    Animal.OCTOPUS -> tr("💧 분할하면 물보라가 촤악! · 이기면 화면에 물방울 폭죽 · 승패 영향 없음", "💧 A splash of water when you split · water-drop fireworks when you win · no effect on winning", zh = "💧 分裂时水花四溅！· 赢了满屏水滴烟花 · 仅外观",
        ja = "💧 分割で水しぶきザバッ！· 勝つと水玉の花火 · 見た目だけ", th = "💧 น้ำกระเซ็นเมื่อแยก · พลุหยดน้ำเมื่อชนะ · ไม่มีผลต่อการชนะ", vi = "💧 Té nước khi chia · pháo hoa giọt nước khi thắng · không ảnh hưởng thắng thua", id = "💧 Cipratan air saat belah · kembang api tetes air saat menang · tak memengaruhi menang", hi = "💧 बाँटने पर पानी की छींटें · जीतने पर पानी की बूँदों की आतिशबाज़ी · जीत पर कोई असर नहीं", ar = "💧 رذاذ ماء عند التقسيم · ألعاب نارية من قطرات الماء عند الفوز · لا تأثير على الفوز", es = "💧 Salpicadura de agua al dividir · fuegos de gotas al ganar · no afecta al resultado", fr = "💧 Éclaboussure d’eau en divisant · feu d’artifice de gouttes en gagnant · sans effet sur la victoire", de = "💧 Wasserspritzer beim Teilen · Wassertropfen-Feuerwerk beim Sieg · kein Einfluss auf den Sieg", pt = "💧 Respingo de água ao dividir · fogos de gotas ao vencer · não afeta a vitória", ru = "💧 Брызги воды при делении · салют из капель при победе · на победу не влияет", tw = "💧 分裂時水花四濺！· 贏了滿螢幕水滴煙花 · 僅外觀")
    Animal.PENGUIN -> tr("🐧 공격하면 빨간 썰매를 타고 쌩! 눈가루·얼음 조각이 튀고 부딪히면 얼음이 와장창\n이기면 썰매 퍼레이드와 눈보라 · 승패 영향 없음",
        "🐧 Attacks ride a red sled — snow spray, ice shards and an icy crash\nWin: sled parade in a snowstorm · no effect on winning",
        zh = "🐧 攻击时坐红色雪橇冲过去！雪粉冰片飞溅，撞上时冰块碎裂\n获胜：雪橇游行与暴风雪 · 不影响胜负",
        es = "🐧 Ataca en trineo rojo: nieve, esquirlas de hielo y choque helado\nVictoria: desfile en trineo con nevada · sin efecto",
        fr = "🐧 Attaque en luge rouge : neige, éclats de glace et choc glacé\nVictoire : parade en luge sous la neige · aucun effet",
        de = "🐧 Angriff auf rotem Schlitten: Schnee, Eissplitter, eisiger Aufprall\nSieg: Schlittenparade im Schneesturm · kein Effekt",
        pt = "🐧 Ataca de trenó vermelho: neve, lascas de gelo e choque gelado\nVitória: desfile de trenó na nevasca · sem efeito",
        ru = "🐧 Атака на красных санках: снег, осколки льда, ледяной удар\nПобеда: парад на санках в метель · без эффекта",
        ja = "🐧 攻撃は赤いソリでシュー！雪と氷のかけら、当たると氷がパリーン\n勝利：ソリのパレードと吹雪 · 勝敗に影響なし", th = "🐧 โจมตีด้วยเลื่อนสีแดง — หิมะฟุ้ง เศษน้ำแข็ง และชนแบบเยือกแข็ง\nชนะ: ขบวนเลื่อนกลางพายุหิมะ · ไม่มีผลต่อการชนะ", vi = "🐧 Tấn công bằng xe trượt đỏ — tuyết tung, mảnh băng và cú va băng giá\nThắng: diễu hành xe trượt trong bão tuyết · không ảnh hưởng thắng thua", id = "🐧 Serangan naik kereta salju merah — semburan salju, pecahan es, dan tabrakan beku\nMenang: parade kereta di badai salju · tak memengaruhi menang", hi = "🐧 हमले लाल स्लेज पर — बर्फ़ की बौछार, बर्फ़ के टुकड़े और बर्फ़ीली टक्कर\nजीत: बर्फ़ीले तूफ़ान में स्लेज परेड · जीत पर कोई असर नहीं", ar = "🐧 الهجمات على زلاجة حمراء — رذاذ ثلج وشظايا جليد واصطدام جليدي\nالفوز: موكب زلاجات في عاصفة ثلجية · لا تأثير على الفوز", tw = "🐧 攻擊時坐紅色雪橇衝過去！雪粉冰片飛濺，撞上時冰塊碎裂\n獲勝：雪橇遊行與暴風雪 · 不影響勝負")
    Animal.PANDA -> tr("📜 장착하고 출석하면 💰 +${Shop.PANDA_CHECKIN_BONUS} 더 (하루 1번) · 이기면 출석 도장 폭죽 · 영구", "📜 Check in while equipped for 💰 +${Shop.PANDA_CHECKIN_BONUS} more (once a day) · check-in stamp fireworks when you win · permanent",
        zh = "📜 装备后签到多得 💰 +${Shop.PANDA_CHECKIN_BONUS}（每天 1 次）· 获胜时放签到印章烟花 · 永久", es = "📜 Equipado: 💰 +${Shop.PANDA_CHECKIN_BONUS} extra al registrarte (1 al día) · fuegos de sellos de asistencia al ganar · permanente",
        fr = "📜 Équipé : 💰 +${Shop.PANDA_CHECKIN_BONUS} en plus à la présence (1/jour) · feux de tampons de présence à la victoire · permanent", de = "📜 Ausgerüstet: 💰 +${Shop.PANDA_CHECKIN_BONUS} beim Check-in (1×/Tag) · Stempel-Feuerwerk beim Sieg · dauerhaft",
        pt = "📜 Equipado: 💰 +${Shop.PANDA_CHECKIN_BONUS} na presença (1 por dia) · fogos de carimbos de presença ao vencer · permanente", ru = "📜 Надета: +${Shop.PANDA_CHECKIN_BONUS} 💰 за вход (1 раз в день) · салют из штампов при победе · навсегда",
        ja = "📜 装備して出席すると 💰 +${Shop.PANDA_CHECKIN_BONUS}（1日1回）· 勝つと出席スタンプの花火 · 永久", th = "📜 เช็กอินขณะใส่อยู่ ได้ 💰 +${Shop.PANDA_CHECKIN_BONUS} เพิ่ม (วันละครั้ง) · พลุตราประทับเช็กอินเมื่อชนะ · ถาวร", vi = "📜 Điểm danh khi đang trang bị được thêm 💰 +${Shop.PANDA_CHECKIN_BONUS} (mỗi ngày một lần) · pháo hoa con dấu điểm danh khi thắng · vĩnh viễn", id = "📜 Absen saat dipakai dapat 💰 +${Shop.PANDA_CHECKIN_BONUS} lagi (sekali sehari) · kembang api stempel absen saat menang · permanen", hi = "📜 लगाए रखकर हाज़िरी लगाएँ और पाएँ 💰 +${Shop.PANDA_CHECKIN_BONUS} और (दिन में एक बार) · जीतने पर हाज़िरी मोहर की आतिशबाज़ी · हमेशा के लिए", ar = "📜 سجّل حضورك وهو مجهّز لتحصل على 💰 +${Shop.PANDA_CHECKIN_BONUS} إضافية (مرة يوميًا) · ألعاب نارية بأختام الحضور عند الفوز · دائم", tw = "📜 裝備後簽到多得 💰 +${Shop.PANDA_CHECKIN_BONUS}（每天 1 次）· 獲勝時放簽到印章煙火 · 永久")
    Animal.DRAGON -> {
        val today = if (p.dragonDay == OnlineRepository.today()) p.dragonCoins else 0
        val mx = Shop.DRAGON_DAILY_MAX
        tr("🔥 상대 방울을 터뜨릴 때마다 💰 +${Shop.DRAGON_POP_COINS}\n(하루 최대 $mx · 오늘 $today/$mx) · 이기면 불꽃이 활활 · 영구",
            "🔥 💰 +${Shop.DRAGON_POP_COINS} every time you pop a rival bubble\n(max $mx a day · today $today/$mx) · flames blaze when you win · permanent",
            zh = "🔥 每次打爆对手泡泡 💰 +${Shop.DRAGON_POP_COINS}\n（每天最多 $mx · 今天 $today/$mx）· 获胜时火焰熊熊 · 永久",
            es = "🔥 💰 +${Shop.DRAGON_POP_COINS} cada vez que revientas una burbuja rival\n(máx. $mx al día · hoy $today/$mx) · llamas ardientes al ganar · permanente",
            fr = "🔥 💰 +${Shop.DRAGON_POP_COINS} à chaque bulle adverse éclatée\n(max $mx par jour · aujourd’hui $today/$mx) · des flammes jaillissent à la victoire · permanent",
            de = "🔥 💰 +${Shop.DRAGON_POP_COINS} für jede geplatzte Gegnerblase\n(max. $mx pro Tag · heute $today/$mx) · Flammen lodern beim Sieg · dauerhaft",
            pt = "🔥 💰 +${Shop.DRAGON_POP_COINS} a cada bolha rival estourada\n(máx. $mx por dia · hoje $today/$mx) · chamas ardentes ao vencer · permanente",
            ru = "🔥 💰 +${Shop.DRAGON_POP_COINS} за каждый лопнутый пузырь соперника\n(макс. $mx в день · сегодня $today/$mx) · при победе пылает огонь · навсегда",
            ja = "🔥 相手の泡を割るたびに 💰 +${Shop.DRAGON_POP_COINS}\n（1日最大$mx · 今日 $today/$mx）· 勝つと炎がメラメラ · 永久", th = "🔥 💰 +${Shop.DRAGON_POP_COINS} ทุกครั้งที่ทำฟองคู่แข่งแตก\n(สูงสุด ${mx} ต่อวัน · วันนี้ ${today}/${mx}) · ไฟลุกโชนเมื่อชนะ · ถาวร", vi = "🔥 💰 +${Shop.DRAGON_POP_COINS} mỗi lần làm vỡ bong bóng đối thủ\n(tối đa ${mx} mỗi ngày · hôm nay ${today}/${mx}) · lửa bùng cháy khi thắng · vĩnh viễn", id = "🔥 💰 +${Shop.DRAGON_POP_COINS} tiap memecahkan gelembung lawan\n(maks ${mx} sehari · hari ini ${today}/${mx}) · api berkobar saat menang · permanen", hi = "🔥 विरोधी का बबल फोड़ने पर हर बार 💰 +${Shop.DRAGON_POP_COINS}\n(दिन में अधिकतम ${mx} · आज ${today}/${mx}) · जीतने पर लपटें धधकती हैं · हमेशा के लिए", ar = "🔥 💰 +${Shop.DRAGON_POP_COINS} كلما فجّرت فقاعة للخصم\n(حتى ${mx} يوميًا · اليوم ${today}/${mx}) · ألسنة لهب عند الفوز · دائم", tw = "🔥 每次打爆對手泡泡 💰 +${Shop.DRAGON_POP_COINS}\n（每天最多 ${mx} · 今天 ${today}/${mx}）· 獲勝時火焰熊熊 · 永久")
    }
    Animal.PINK_CAT -> tr("✨ 영구 스킨 · 💗 하트 타이머, 이기면 하트 비 (승패 영향 없음)", "✨ Permanent skin · 💗 Heart timer, heart rain when you win (no effect on winning)",
        zh = "✨ 永久皮肤 · 💗 爱心计时条，获胜时下起爱心雨（不影响胜负）", es = "✨ Aspecto permanente · 💗 Temporizador de corazones y lluvia de corazones al ganar (no afecta al resultado)", fr = "✨ Skin permanent · 💗 Minuteur en cœurs, pluie de cœurs à la victoire (sans effet sur la victoire)",
        de = "✨ Dauerhafter Skin · 💗 Herz-Timer, Herzregen beim Sieg (kein Einfluss aufs Gewinnen)", pt = "✨ Skin permanente · 💗 Timer de corações e chuva de corações ao vencer (não afeta a vitória)", ru = "✨ Навсегда · 💗 Таймер-сердечко, дождь из сердечек при победе (на победу не влияет)", ja = "✨ 永久スキン · 💗 ハートのタイマー、勝つとハートの雨（勝敗に影響なし）", th = "✨ สกินถาวร · 💗 นาฬิกาหัวใจ ฝนหัวใจเมื่อชนะ (ไม่มีผลต่อการชนะ)", vi = "✨ Skin vĩnh viễn · 💗 Đồng hồ trái tim, mưa tim khi thắng (không ảnh hưởng thắng thua)", id = "✨ Skin permanen · 💗 Timer hati, hujan hati saat menang (tak memengaruhi menang)", hi = "✨ हमेशा की स्किन · 💗 दिल वाला टाइमर, जीतने पर दिलों की बारिश (जीत पर कोई असर नहीं)", ar = "✨ مظهر دائم · 💗 مؤقّت القلوب، مطر قلوب عند الفوز (لا تأثير على الفوز)", tw = "✨ 永久造型 · 💗 愛心計時條，獲勝時下起愛心雨（不影響勝負）")
    Animal.BLACK_CAT -> tr("✨ 영구 스킨 · 🌙 밤하늘 타이머, 이기면 달과 별이 쏟아져요 (승패 영향 없음)", "✨ Permanent skin · 🌙 Night-sky timer, moons and stars rain when you win (no effect on winning)",
        zh = "✨ 永久皮肤 · 🌙 夜空计时条，获胜时月亮星星落下（不影响胜负）", es = "✨ Aspecto permanente · 🌙 Temporizador de cielo nocturno y lluvia de lunas y estrellas al ganar (no afecta al resultado)", fr = "✨ Skin permanent · 🌙 Minuteur ciel nocturne, pluie de lunes et d’étoiles à la victoire (sans effet sur la victoire)",
        de = "✨ Dauerhafter Skin · 🌙 Nachthimmel-Timer, Monde und Sterne beim Sieg (kein Einfluss aufs Gewinnen)", pt = "✨ Skin permanente · 🌙 Timer de céu noturno e chuva de luas e estrelas ao vencer (não afeta a vitória)", ru = "✨ Навсегда · 🌙 Таймер ночного неба, луны и звёзды при победе (на победу не влияет)", ja = "✨ 永久スキン · 🌙 夜空のタイマー、勝つと月と星が降る（勝敗に影響なし）", th = "✨ สกินถาวร · 🌙 นาฬิกาท้องฟ้ายามค่ำ ฝนดาวและพระจันทร์เมื่อชนะ (ไม่มีผลต่อการชนะ)", vi = "✨ Skin vĩnh viễn · 🌙 Đồng hồ trời đêm, mưa trăng sao khi thắng (không ảnh hưởng thắng thua)", id = "✨ Skin permanen · 🌙 Timer langit malam, hujan bulan dan bintang saat menang (tak memengaruhi menang)", hi = "✨ हमेशा की स्किन · 🌙 रात के आसमान वाला टाइमर, जीतने पर चाँद-तारों की बारिश (जीत पर कोई असर नहीं)", ar = "✨ مظهر دائم · 🌙 مؤقّت سماء الليل، مطر أقمار ونجوم عند الفوز (لا تأثير على الفوز)", tw = "✨ 永久造型 · 🌙 夜空計時條，獲勝時月亮星星落下（不影響勝負）")
    Animal.SNOW_HAMSTER -> tr("✨ 영구 스킨 · ❄️ 내 타이머가 얼음 게이지로, 이기면 눈송이 비 (승패 영향 없음)", "✨ Permanent skin · ❄️ Icy timer, snow rain when you win (no effect on winning)",
        zh = "✨ 永久皮肤 · ❄️ 冰雪计时条，获胜时下雪（不影响胜负）", es = "✨ Aspecto permanente · ❄️ Temporizador de hielo y nieve al ganar", fr = "✨ Skin permanent · ❄️ Minuteur de glace, neige à la victoire",
        de = "✨ Dauerhafter Skin · ❄️ Eis-Timer, Schnee beim Sieg", pt = "✨ Skin permanente · ❄️ Timer de gelo e neve ao vencer", ru = "✨ Навсегда · ❄️ Ледяной таймер, снег при победе", ja = "✨ 永久スキン · ❄️ 氷のタイマー、勝つと雪", th = "✨ สกินถาวร · ❄️ นาฬิกาน้ำแข็ง ฝนหิมะเมื่อชนะ (ไม่มีผลต่อการชนะ)", vi = "✨ Skin vĩnh viễn · ❄️ Đồng hồ băng, mưa tuyết khi thắng (không ảnh hưởng thắng thua)", id = "✨ Skin permanen · ❄️ Timer es, hujan salju saat menang (tak memengaruhi menang)", hi = "✨ हमेशा की स्किन · ❄️ बर्फ़ीला टाइमर, जीतने पर बर्फ़ की बारिश (जीत पर कोई असर नहीं)", ar = "✨ مظهر دائم · ❄️ مؤقّت جليدي، مطر ثلج عند الفوز (لا تأثير على الفوز)", tw = "✨ 永久造型 · ❄️ 冰雪計時條，獲勝時下雪（不影響勝負）")
    Animal.GOLD_HAMSTER -> tr("✨ 영구 스킨 · 🏆 황금 타이머, 이기면 금가루 폭죽이 팡팡 (승패 영향 없음)", "✨ Permanent skin · 🏆 Golden timer, gold fireworks when you win (no effect on winning)",
        zh = "✨ 永久皮肤 · 🏆 黄金计时条，获胜时金粉烟花（不影响胜负）", es = "✨ Aspecto permanente · 🏆 Temporizador dorado y fuegos de oro al ganar", fr = "✨ Skin permanent · 🏆 Minuteur doré, feux d’or à la victoire",
        de = "✨ Dauerhafter Skin · 🏆 Gold-Timer, Goldfeuerwerk beim Sieg", pt = "✨ Skin permanente · 🏆 Timer dourado e fogos de ouro ao vencer", ru = "✨ Навсегда · 🏆 Золотой таймер, золотой салют при победе", ja = "✨ 永久スキン · 🏆 黄金タイマー、勝つと金粉の花火", th = "✨ สกินถาวร · 🏆 นาฬิกาทอง พลุทองเมื่อชนะ (ไม่มีผลต่อการชนะ)", vi = "✨ Skin vĩnh viễn · 🏆 Đồng hồ vàng, pháo hoa vàng khi thắng (không ảnh hưởng thắng thua)", id = "✨ Skin permanen · 🏆 Timer emas, kembang api emas saat menang (tak memengaruhi menang)", hi = "✨ हमेशा की स्किन · 🏆 सुनहरा टाइमर, जीतने पर सुनहरी आतिशबाज़ी (जीत पर कोई असर नहीं)", ar = "✨ مظهر دائم · 🏆 مؤقّت ذهبي، ألعاب نارية ذهبية عند الفوز (لا تأثير على الفوز)", tw = "✨ 永久造型 · 🏆 黃金計時條，獲勝時金粉煙花（不影響勝負）")
    Animal.TRAITOR_CAT -> tr("✨ 영구 스킨 · 🐱 고양이 왕국을 배신하고 햄스터 독립을 돕는 고양이! 무지개 스카프와 햄스터 배지 (승패 영향 없음)",
        "✨ Permanent skin · 🐱 A cat who betrayed the Cat Kingdom to help the hamsters win independence! Rainbow scarf and hamster badge (no effect on winning)",
        zh = "✨ 永久皮肤 · 🐱 背叛猫咪王国、帮助仓鼠独立的猫！彩虹围巾和仓鼠徽章（不影响胜负）", es = "✨ Aspecto permanente · 🐱 ¡Un gato que traicionó al Reino Gatuno para ayudar a los hámsteres! (no afecta al resultado)",
        fr = "✨ Skin permanent · 🐱 Un chat qui a trahi le Royaume des chats pour aider les hamsters ! (sans effet)", de = "✨ Dauerhafter Skin · 🐱 Eine Katze, die das Katzenreich verraten hat, um den Hamstern zu helfen! (kein Effekt)",
        pt = "✨ Skin permanente · 🐱 Um gato que traiu o Reino dos Gatos para ajudar os hamsters! (sem efeito)", ru = "✨ Навсегда · 🐱 Кот, предавший Кошачье королевство ради хомяков! (без эффекта)",
        ja = "✨ 永久スキン · 🐱 ネコ王国をうらぎってハムスターの独立を手伝うネコ！にじのスカーフとハムスターバッジ（勝敗に影響なし）", hi = "✨ हमेशा की स्किन · 🐱 बिल्ली राज्य से बगावत करके हैम्स्टरों की आज़ादी में मदद करने वाली बिल्ली! इंद्रधनुषी दुपट्टा और हैम्स्टर बैज (जीत पर कोई असर नहीं)", ar = "✨ مظهر دائم · 🐱 قطّ خان مملكة القطط ليساعد الهامستر على الاستقلال! وشاح قوس قزح وشارة هامستر (لا تأثير على الفوز)", th = "✨ สกินถาวร · 🐱 แมวที่ทรยศอาณาจักรแมวเพื่อช่วยแฮมสเตอร์ให้ได้อิสรภาพ! ผ้าพันคอสีรุ้งและเข็มกลัดแฮมสเตอร์ (ไม่มีผลต่อการชนะ)", vi = "✨ Skin vĩnh viễn · 🐱 Chú mèo phản bội Vương quốc Mèo để giúp hamster giành độc lập! Khăn cầu vồng và huy hiệu hamster (không ảnh hưởng thắng thua)", id = "✨ Skin permanen · 🐱 Kucing yang mengkhianati Kerajaan Kucing demi membantu hamster merdeka! Syal pelangi dan lencana hamster (tidak memengaruhi kemenangan)", tw = "✨ 永久造型 · 🐱 背叛貓咪王國、幫助倉鼠獨立的貓！彩虹圍巾和倉鼠徽章（不影響勝負）")
    Animal.RABBIT -> rabbitDesc(p)
    Animal.KNIGHT -> knightDesc(p)
    Animal.MORPH -> morphDesc()
    Animal.TREASURE -> CharText.treasureDesc(Shop.TREASURE_CHANCE_PCT, Shop.TREASURE_DAILY_MAX, if (p.treasureDay == OnlineRepository.today()) p.treasureCount else 0)
    Animal.ORACLE -> CharText.oracleDesc
    Animal.SANTA -> LimitedText.santaDesc(
        Shop.SANTA_FIRST_WIN_COINS, Shop.SANTA_WIN_COINS, Shop.SANTA_DAILY_MAX,
        if (p.santaDay == OnlineRepository.today()) p.santaCoins else 0,
    )
    Animal.NEW_YEAR -> LimitedText.newYearDesc(Shop.NEW_YEAR_MIN, Shop.NEW_YEAR_MAX, Shop.NEW_YEAR_JACKPOT_PCT)
    Animal.CROWN -> PremiumText.crownDesc(
        Shop.CROWN_FIRST_WIN_COINS, Shop.CROWN_WIN_COINS, Shop.CROWN_DAILY_MAX,
        if (p.crownDay == OnlineRepository.today()) p.crownCoins else 0,
    )
    Animal.SPACE -> PremiumText.spaceDesc(
        Shop.SPACE_STARS_RANDOM, Shop.SPACE_STARS_FRIEND, Shop.SPACE_STARS_PER_POTION, Shop.SPACE_DAILY_POTIONS,
        p.spaceStars, if (p.spaceDay == OnlineRepository.today()) p.spacePotions else 0,
    )
    Animal.PIRATE -> PremiumText.pirateDesc(
        Shop.PIRATE_WIN_COINS, Shop.PIRATE_BIG_COINS, Shop.PIRATE_DAILY_MAX,
        if (p.pirateDay == OnlineRepository.today()) p.pirateCoins else 0,
        Shop.PIRATE_MAP_STREAK, Shop.PIRATE_MAP_COINS, Shop.PIRATE_MAP_DAILY, p.pirateStreak,
    )
    Animal.STRAY_CAT -> CatText.strayDesc(
        Shop.STRAY_LOSS_COINS, Shop.STRAY_DAILY_MAX,
        if (p.strayDay == OnlineRepository.today()) p.strayCoins else 0,
    )
    Animal.NINJA_CAT -> CatText.ninjaDesc(
        Shop.NINJA_QUICK_SEC, Shop.NINJA_DAILY_MAX,
        if (p.ninjaDay == OnlineRepository.today()) p.ninjaCoins else 0, Shop.NINJA_REVEAL_SEC,
    )
    Animal.SPY_CAT -> CatText.spyDesc(p.spyLoot.joinToString(" + ") { it.label })
    Animal.YARN_CAT -> NewCatText.yarnDesc(
        Shop.YARN_SPLIT_COINS, Shop.YARN_DAILY_MAX, if (p.yarnDay == OnlineRepository.today()) p.yarnCoins else 0,
    )
    Animal.BOX_CAT -> NewCatText.boxDesc(
        Shop.BOX_SAVE_PCT, Shop.BOX_DAILY_MAX, if (p.boxDay == OnlineRepository.today()) p.boxSaves else 0,
    )
    Animal.NIGHT_CAT -> NewCatText.nightDesc(
        Shop.NIGHT_WIN_COINS, Shop.NIGHT_DAILY_MAX, if (p.nightDay == OnlineRepository.today()) p.nightCoins else 0,
        Shop.NIGHT_FROM, Shop.NIGHT_UNTIL,
    )
    Animal.NINE_CAT -> NewCatText.nineDesc(Shop.NINE_LIVES, OnlineRepository.livesLeft(p))
    Animal.TWIN -> CharText.twinDesc(
        Shop.twinFx(p.twinPick, p.skins, p.score).joinToString(" + ") { it.label }.ifEmpty { CharText.twinNone },
    )
    else -> tr("✨ 영구 스킨 · 효과 없음", "✨ Permanent skin · no effect", zh = "✨ 永久皮肤 · 无效果", es = "✨ Aspecto permanente · sin efecto",
        fr = "✨ Skin permanent · aucun effet", de = "✨ Dauerhafter Skin · kein Effekt", pt = "✨ Skin permanente · sem efeito",
        ru = "✨ Навсегда · без эффекта", ja = "✨ 永久スキン · 効果なし", th = "✨ สกินถาวร · ไม่มีผล", vi = "✨ Skin vĩnh viễn · không có hiệu ứng", id = "✨ Skin permanen · tanpa efek", hi = "✨ हमेशा की स्किन · कोई असर नहीं", ar = "✨ مظهر دائم · بلا تأثير", tw = "✨ 永久造型 · 無效果")
}

/** 공격받은 상대 방울에 남는 흔적 설명 (모습만) */
private fun markDesc(a: Animal): String = when (a) {
    Animal.TREASURE -> CharText.markTreasure
    Animal.ORACLE -> CharText.markOracle
    Animal.TWIN -> CharText.markTwin
    Animal.SANTA -> markDesc(Animal.PENGUIN)       // ☃️ 눈이 소복이 (펭귄과 같은 흔적)
    Animal.NEW_YEAR -> markDesc(Animal.LUCKY_CAT)  // 🧧 빨간 福 도장 (복햄이와 같은 흔적)
    Animal.CROWN -> PremiumText.markCrown
    Animal.SPACE -> PremiumText.markSpace
    Animal.PIRATE -> PremiumText.markPirate
    Animal.STRAY_CAT -> CatText.markStray
    Animal.NINJA_CAT -> CatText.markNinja
    Animal.SPY_CAT -> CatText.markSpy
    Animal.YARN_CAT -> NewCatText.markYarn
    Animal.BOX_CAT -> NewCatText.markBox
    Animal.NIGHT_CAT -> NewCatText.markNight
    Animal.NINE_CAT -> NewCatText.markNine
    Animal.SNOW_HAMSTER -> tr("❄️ 공격하면 맞은 방울이 꽁꽁 얼었다가 쨍그랑! (모습만)", "❄️ Hit bubbles freeze over, then shatter! (look only)", ja = "❄️ 攻撃した泡がカチコチに凍ってパリン！（見た目だけ）", zh = "❄️ 被打的泡泡结冰后啪地碎裂！（仅外观）", th = "❄️ ฟองที่โดนจะแข็งเป็นน้ำแข็งแล้วแตก! (แค่หน้าตา)", vi = "❄️ Bong bóng trúng đòn đóng băng rồi vỡ vụn! (chỉ ngoại hình)", id = "❄️ Gelembung yang kena membeku lalu pecah! (tampilan saja)", hi = "❄️ चोट खाए बबल जम जाते हैं, फिर चकनाचूर! (सिर्फ़ रूप)", ar = "❄️ الفقاعات المصابة تتجمد ثم تتحطم! (شكل فقط)", es = "❄️ ¡Las burbujas golpeadas se congelan y luego se rompen! (solo aspecto)", fr = "❄️ Les bulles touchées gèlent puis volent en éclats ! (look seulement)", de = "❄️ Getroffene Blasen frieren ein und zerspringen! (nur Optik)", pt = "❄️ As bolhas atingidas congelam e depois se estilhaçam! (só visual)", ru = "❄️ Пузыри после удара замерзают и разбиваются! (только вид)", tw = "❄️ 被打的泡泡結冰後啪地碎裂！（僅外觀）")
    Animal.GOLD_HAMSTER -> tr("✨ 공격하면 맞은 방울이 금빛으로 반짝 코팅 (모습만)", "✨ Hit bubbles get a shiny gold coat (look only)", ja = "✨ 攻撃した泡が金色にキラリ（見た目だけ）", zh = "✨ 被打的泡泡镀上金光（仅外观）", th = "✨ ฟองที่โดนจะเคลือบทองวาววับ (แค่หน้าตา)", vi = "✨ Bong bóng trúng đòn được phủ vàng óng (chỉ ngoại hình)", id = "✨ Gelembung yang kena dilapisi emas berkilau (tampilan saja)", hi = "✨ चोट खाए बबल पर चमकदार सुनहरी परत (सिर्फ़ रूप)", ar = "✨ الفقاعات المصابة تكتسي بطبقة ذهبية لامعة (شكل فقط)", es = "✨ Las burbujas golpeadas se cubren de oro brillante (solo aspecto)", fr = "✨ Les bulles touchées se couvrent d’or brillant (look seulement)", de = "✨ Getroffene Blasen bekommen einen glänzenden Goldüberzug (nur Optik)", pt = "✨ As bolhas atingidas ganham uma camada de ouro brilhante (só visual)", ru = "✨ Пузыри после удара покрываются блестящим золотом (только вид)", tw = "✨ 被打的泡泡鍍上金光（僅外觀）")
    Animal.PINK_CAT -> tr("💕 공격하면 맞은 방울에 하트 뿅뿅, 볼이 발그레 (모습만)", "💕 Hit bubbles blush and float hearts (look only)", ja = "💕 攻撃した泡にハートがポンポン（見た目だけ）", zh = "💕 被打的泡泡冒出爱心、脸红（仅外观）", th = "💕 ฟองที่โดนจะแก้มแดงและมีหัวใจลอย (แค่หน้าตา)", vi = "💕 Bong bóng trúng đòn ửng hồng và bay tim (chỉ ngoại hình)", id = "💕 Gelembung yang kena merona dan muncul hati (tampilan saja)", hi = "💕 चोट खाए बबल शरमाते हैं और दिल उड़ते हैं (सिर्फ़ रूप)", ar = "💕 الفقاعات المصابة تخجل وتطفو منها القلوب (شكل فقط)", es = "💕 Las burbujas golpeadas se sonrojan y sueltan corazones (solo aspecto)", fr = "💕 Les bulles touchées rougissent et font flotter des cœurs (look seulement)", de = "💕 Getroffene Blasen erröten und lassen Herzen schweben (nur Optik)", pt = "💕 As bolhas atingidas coram e soltam corações (só visual)", ru = "💕 Пузыри после удара краснеют, вокруг летают сердечки (только вид)", tw = "💕 被打的泡泡冒出愛心、臉紅（僅外觀）")
    Animal.BLACK_CAT -> tr("🐾 공격하면 맞은 방울에 발톱 자국 슥슥 (모습만)", "🐾 Hit bubbles get claw marks (look only)", ja = "🐾 攻撃した泡にツメあとシュッシュッ（見た目だけ）", zh = "🐾 被打的泡泡留下爪痕（仅外观）", th = "🐾 ฟองที่โดนจะมีรอยข่วน (แค่หน้าตา)", vi = "🐾 Bong bóng trúng đòn có vết cào (chỉ ngoại hình)", id = "🐾 Gelembung yang kena dapat bekas cakaran (tampilan saja)", hi = "🐾 चोट खाए बबल पर पंजों के निशान (सिर्फ़ रूप)", ar = "🐾 آثار مخالب على الفقاعات المصابة (شكل فقط)", es = "🐾 Las burbujas golpeadas reciben arañazos (solo aspecto)", fr = "🐾 Les bulles touchées reçoivent des griffures (look seulement)", de = "🐾 Getroffene Blasen bekommen Kratzspuren (nur Optik)", pt = "🐾 As bolhas atingidas ganham arranhões (só visual)", ru = "🐾 На пузырях после удара остаются царапины (только вид)", tw = "🐾 被打的泡泡留下爪痕（僅外觀）")
    Animal.LUCKY_CAT -> tr("🧧 공격하면 맞은 방울에 빨간 福 도장 쾅! (모습만)", "🧧 Hit bubbles get a red 福 stamp! (look only)", ja = "🧧 攻撃した泡に赤い「福」のハンコ！（見た目だけ）", zh = "🧧 被打的泡泡盖上红色「福」印章！（仅外观）", th = "🧧 ฟองที่โดนจะถูกประทับตรา 福 สีแดง! (แค่หน้าตา)", vi = "🧧 Bong bóng trúng đòn được đóng dấu 福 đỏ! (chỉ ngoại hình)", id = "🧧 Gelembung yang kena dapat cap 福 merah! (tampilan saja)", hi = "🧧 चोट खाए बबल पर लाल 福 मोहर! (सिर्फ़ रूप)", ar = "🧧 ختم 福 أحمر على الفقاعات المصابة! (شكل فقط)", es = "🧧 ¡Las burbujas golpeadas reciben un sello rojo 福! (solo aspecto)", fr = "🧧 Les bulles touchées reçoivent un tampon rouge 福 ! (look seulement)", de = "🧧 Getroffene Blasen bekommen einen roten 福-Stempel! (nur Optik)", pt = "🧧 As bolhas atingidas ganham um carimbo vermelho 福! (só visual)", ru = "🧧 На пузырях после удара — красная печать 福! (только вид)", tw = "🧧 被打的泡泡蓋上紅色「福」印章！（僅外觀）")
    Animal.OCTOPUS -> tr("💧 공격하면 맞은 방울에 물보라 촤악 (모습만)", "💧 Hit bubbles get a splash of water (look only)", ja = "💧 攻撃した泡に水しぶきザバッ（見た目だけ）", zh = "💧 被打的泡泡溅起水花（仅外观）", th = "💧 ฟองที่โดนจะมีน้ำกระเซ็น (แค่หน้าตา)", vi = "💧 Bong bóng trúng đòn bị té nước (chỉ ngoại hình)", id = "💧 Gelembung yang kena terciprat air (tampilan saja)", hi = "💧 चोट खाए बबल पर पानी की छींटें (सिर्फ़ रूप)", ar = "💧 رذاذ ماء على الفقاعات المصابة (شكل فقط)", es = "💧 Las burbujas golpeadas reciben una salpicadura de agua (solo aspecto)", fr = "💧 Les bulles touchées reçoivent une éclaboussure d’eau (look seulement)", de = "💧 Getroffene Blasen bekommen einen Wasserspritzer (nur Optik)", pt = "💧 As bolhas atingidas levam um respingo de água (só visual)", ru = "💧 Пузыри после удара обрызгивает водой (только вид)", tw = "💧 被打的泡泡濺起水花（僅外觀）")
    Animal.PENGUIN -> tr("☃️ 공격하면 맞은 방울에 눈이 소복이 쌓였다 털려요 (모습만)", "☃️ Snow piles up on hit bubbles, then shakes off (look only)", ja = "☃️ 攻撃した泡に雪がこんもり（見た目だけ）", zh = "☃️ 被打的泡泡积满雪又抖落（仅外观）", th = "☃️ หิมะกองบนฟองที่โดน แล้วสะบัดหลุด (แค่หน้าตา)", vi = "☃️ Tuyết phủ lên bong bóng trúng đòn rồi rũ xuống (chỉ ngoại hình)", id = "☃️ Salju menumpuk di gelembung yang kena lalu rontok (tampilan saja)", hi = "☃️ चोट खाए बबल पर बर्फ़ जमती है, फिर झड़ जाती है (सिर्फ़ रूप)", ar = "☃️ يتراكم الثلج على الفقاعات المصابة ثم ينفض (شكل فقط)", es = "☃️ La nieve se acumula en las burbujas golpeadas y luego se sacude (solo aspecto)", fr = "☃️ La neige s’entasse sur les bulles touchées puis tombe (look seulement)", de = "☃️ Auf getroffenen Blasen türmt sich Schnee und fällt dann ab (nur Optik)", pt = "☃️ A neve se acumula nas bolhas atingidas e depois cai (só visual)", ru = "☃️ На пузырях после удара копится снег, а потом осыпается (только вид)", tw = "☃️ 被打的泡泡積滿雪又抖落（僅外觀）")
    Animal.PANDA -> tr("💮 공격하면 맞은 방울에 빨간 출석 도장 쾅 (모습만)", "💮 Hit bubbles get a red check-in stamp (look only)", ja = "💮 攻撃した泡に赤い出席スタンプ（見た目だけ）", zh = "💮 被打的泡泡盖上红色签到章（仅外观）", th = "💮 ฟองที่โดนจะถูกประทับตราเช็กอินสีแดง (แค่หน้าตา)", vi = "💮 Bong bóng trúng đòn được đóng dấu điểm danh đỏ (chỉ ngoại hình)", id = "💮 Gelembung yang kena dapat cap absen merah (tampilan saja)", hi = "💮 चोट खाए बबल पर लाल हाज़िरी मोहर (सिर्फ़ रूप)", ar = "💮 ختم حضور أحمر على الفقاعات المصابة (شكل فقط)", es = "💮 Las burbujas golpeadas reciben un sello rojo de asistencia (solo aspecto)", fr = "💮 Les bulles touchées reçoivent un tampon rouge de présence (look seulement)", de = "💮 Getroffene Blasen bekommen einen roten Check-in-Stempel (nur Optik)", pt = "💮 As bolhas atingidas ganham um carimbo vermelho de presença (só visual)", ru = "💮 На пузырях после удара — красная печать отметки (только вид)", tw = "💮 被打的泡泡蓋上紅色簽到章（僅外觀）")
    Animal.DRAGON -> tr("🔥 공격하면 맞은 방울에 불꽃 화르륵, 연기 모락 (모습만)", "🔥 Hit bubbles catch fire and smoke (look only)", ja = "🔥 攻撃した泡にほのおボウッ（見た目だけ）", zh = "🔥 被打的泡泡着火冒烟（仅外观）", th = "🔥 ฟองที่โดนจะติดไฟและมีควัน (แค่หน้าตา)", vi = "🔥 Bong bóng trúng đòn bốc cháy và bốc khói (chỉ ngoại hình)", id = "🔥 Gelembung yang kena terbakar dan berasap (tampilan saja)", hi = "🔥 चोट खाए बबल में आग और धुआँ (सिर्फ़ रूप)", ar = "🔥 الفقاعات المصابة تشتعل ويتصاعد منها الدخان (شكل فقط)", es = "🔥 Las burbujas golpeadas arden y echan humo (solo aspecto)", fr = "🔥 Les bulles touchées prennent feu et fument (look seulement)", de = "🔥 Getroffene Blasen fangen Feuer und qualmen (nur Optik)", pt = "🔥 As bolhas atingidas pegam fogo e soltam fumaça (só visual)", ru = "🔥 Пузыри после удара горят и дымятся (только вид)", tw = "🔥 被打的泡泡著火冒煙（僅外觀）")
    Animal.RABBIT -> tr("🚩 공격하면 맞은 방울에 Win 깃발이 콕! (모습만)", "🚩 A \"Win\" flag gets planted on hit bubbles (look only)", ja = "🚩 攻撃した泡に「Win」の旗がグサッ（見た目だけ）", zh = "🚩 被打的泡泡插上 Win 小旗（仅外观）", th = "🚩 ปักธง \"ชนะ\" บนฟองที่โดน (แค่หน้าตา)", vi = "🚩 Cắm cờ \"Thắng\" lên bong bóng trúng đòn (chỉ ngoại hình)", id = "🚩 Bendera \"Menang\" ditancap di gelembung yang kena (tampilan saja)", hi = "🚩 चोट खाए बबल पर \"जीत\" का झंडा गड़ता है (सिर्फ़ रूप)", ar = "🚩 يُغرس علم \"فوز\" على الفقاعات المصابة (شكل فقط)", es = "🚩 Se clava una bandera de \"Victoria\" en las burbujas golpeadas (solo aspecto)", fr = "🚩 Un drapeau « Victoire » est planté sur les bulles touchées (look seulement)", de = "🚩 Auf getroffenen Blasen wird eine „Sieg“-Flagge gehisst (nur Optik)", pt = "🚩 Uma bandeira de \"Vitória\" é fincada nas bolhas atingidas (só visual)", ru = "🚩 На пузырях после удара втыкается флаг «Победа» (только вид)", tw = "🚩 被打的泡泡插上 Win 小旗（僅外觀）")
    Animal.KNIGHT -> tr("⚔️ 공격하면 맞은 방울을 칼로 쓱! 베고 불꽃이 번쩍 (모습만)", "⚔️ Hit bubbles get a swift sword slash and sparks (look only)", ja = "⚔️ 攻撃した泡を剣でスパッ！火花がキラリ（見た目だけ）", zh = "⚔️ 被打的泡泡被剑唰地一斩，火花四溅（仅外观）", th = "⚔️ ฟองที่โดนจะถูกฟันฉับพร้อมประกายไฟ (แค่หน้าตา)", vi = "⚔️ Bong bóng trúng đòn bị chém một nhát và tóe lửa (chỉ ngoại hình)", id = "⚔️ Gelembung yang kena ditebas pedang dan berpercik (tampilan saja)", hi = "⚔️ चोट खाए बबल पर तलवार का तेज़ वार और चिंगारियाँ (सिर्फ़ रूप)", ar = "⚔️ ضربة سيف سريعة وشرر على الفقاعات المصابة (شكل فقط)", es = "⚔️ Las burbujas golpeadas reciben un rápido tajo de espada y chispas (solo aspecto)", fr = "⚔️ Les bulles touchées reçoivent un coup d’épée rapide et des étincelles (look seulement)", de = "⚔️ Getroffene Blasen bekommen einen schnellen Schwerthieb und Funken (nur Optik)", pt = "⚔️ As bolhas atingidas levam um golpe rápido de espada e faíscas (só visual)", ru = "⚔️ По пузырям после удара — быстрый взмах меча и искры (только вид)", tw = "⚔️ 被打的泡泡被劍唰地一斬，火花四濺（僅外觀）")
    Animal.TRAITOR_CAT -> tr("🐾 공격하면 맞은 방울에 고양이 발도장 콩! (모습만)", "🐾 Hit bubbles get a cat paw print! (look only)", ja = "🐾 攻撃した泡にネコの足あとがポン！（見た目だけ）", hi = "🐾 चोट खाए बबल पर बिल्ली के पंजे की छाप! (सिर्फ़ रूप)", ar = "🐾 أثر مخلب قطة على الفقاعات المصابة! (شكل فقط)", zh = "🐾 被攻击的泡泡会留下猫爪印！（仅外观）", es = "🐾 ¡Las burbujas golpeadas reciben una huella de gato! (solo aspecto)", fr = "🐾 Les bulles touchées reçoivent une empreinte de patte de chat ! (look seulement)", de = "🐾 Getroffene Blasen bekommen einen Katzenpfotenabdruck! (nur Optik)", pt = "🐾 As bolhas atingidas ganham uma marca de pata de gato! (só visual)", ru = "🐾 На пузырях после удара остаётся кошачья лапка! (только вид)", th = "🐾 ฟองที่โดนโจมตีจะมีรอยเท้าแมว! (แค่หน้าตา)", vi = "🐾 Bong bóng bị đánh sẽ có dấu chân mèo! (chỉ là hình)", id = "🐾 Gelembung yang kena dapat cap kaki kucing! (hanya tampilan)", tw = "🐾 被攻擊的泡泡會留下貓爪印！（僅外觀）")
    Animal.MORPH -> tr("🍃 공격하면 맞은 방울에 나뭇잎이 팔랑 붙었다가 펑! (모습만)", "🍃 Leaves flutter onto hit bubbles, then poof! (look only)", ja = "🍃 攻撃した泡に葉っぱがひらり、そしてポン！（見た目だけ）", zh = "🍃 被打的泡泡粘上树叶，然后砰！（仅外观）", th = "🍃 ใบไม้ปลิวมาติดฟองที่โดน แล้วปุ๊บ! (แค่หน้าตา)", vi = "🍃 Lá bay dính lên bong bóng trúng đòn rồi bùm! (chỉ ngoại hình)", id = "🍃 Daun beterbangan menempel di gelembung yang kena, lalu puf! (tampilan saja)", hi = "🍃 चोट खाए बबल पर पत्तियाँ उड़कर गिरती हैं, फिर पूफ़! (सिर्फ़ रूप)", ar = "🍃 أوراق ترفرف على الفقاعات المصابة ثم بوف! (شكل فقط)", es = "🍃 Las hojas revolotean sobre las burbujas golpeadas y ¡puf! (solo aspecto)", fr = "🍃 Des feuilles voltigent sur les bulles touchées, puis pouf ! (look seulement)", de = "🍃 Blätter flattern auf getroffene Blasen, dann puff! (nur Optik)", pt = "🍃 Folhas caem nas bolhas atingidas e depois puf! (só visual)", ru = "🍃 На пузыри после удара слетают листья — и пуф! (только вид)", tw = "🍃 被打的泡泡黏上樹葉，然後砰！（僅外觀）")
    Animal.UNICORN -> tr("🌈 공격하면 맞은 방울에 무지개 고리와 별가루 반짝 (모습만)", "🌈 Rainbow rings and stardust swirl on hit bubbles (look only)", ja = "🌈 攻撃した泡に虹の輪と星くず（見た目だけ）", zh = "🌈 被打的泡泡环绕彩虹和星尘（仅外观）", th = "🌈 วงแหวนสายรุ้งและผงดาวหมุนบนฟองที่โดน (แค่หน้าตา)", vi = "🌈 Vòng cầu vồng và bụi sao xoáy trên bong bóng trúng đòn (chỉ ngoại hình)", id = "🌈 Cincin pelangi dan debu bintang berputar di gelembung yang kena (tampilan saja)", hi = "🌈 चोट खाए बबल पर इंद्रधनुषी छल्ले और तारों की धूल घूमती है (सिर्फ़ रूप)", ar = "🌈 حلقات قوس قزح وغبار نجوم يدور على الفقاعات المصابة (شكل فقط)", es = "🌈 Anillos arcoíris y polvo de estrellas giran en las burbujas golpeadas (solo aspecto)", fr = "🌈 Anneaux arc-en-ciel et poussière d’étoiles tourbillonnent sur les bulles touchées (look seulement)", de = "🌈 Regenbogenringe und Sternenstaub wirbeln um getroffene Blasen (nur Optik)", pt = "🌈 Anéis de arco-íris e poeira de estrelas giram nas bolhas atingidas (só visual)", ru = "🌈 Вокруг пузырей после удара кружат радужные кольца и звёздная пыль (только вид)", tw = "🌈 被打的泡泡環繞彩虹和星塵（僅外觀）")
    else -> ""
}

/** 🦄 유니콘 상점 설명: 무지개 축복 */
private fun unicornDesc(p: com.bubble.game.data.Profile, min: Int): String {
    val today = if (p.unicornDay == OnlineRepository.today()) p.unicornCoins else 0
    val c = Shop.UNICORN_WIN_COINS
    val mx = Shop.UNICORN_DAILY_MAX
    return tr("🌈 무지개 축복!\n· 이길 때마다 💰 +$c (하루 최대 $mx · 오늘 $today/$mx)\n· 매칭되면 상대에게 \"다이아 전용 유니콘 등장!\"\n· 랭킹에서 닉네임이 무지개색 · 이기면 무지개와 별 폭죽\n· 판매하지 않아요: 💎 다이아 계급(${min}점)부터 무료로 장착\n· 랜덤 매칭·점수 걸린 친구 대전만",
        "🌈 Rainbow blessing!\n· 💰 +$c per win (max $mx a day · today $today/$mx)\n· Rivals see \"A Diamond-only Unicorn appears!\"\n· Rainbow name on the leaderboard · rainbow & star fireworks when you win\n· Not for sale: free from 💎 Diamond (${min} pts)\n· Random & scored friend matches",
        zh = "🌈 彩虹祝福！\n· 每胜 💰 +$c（每天最多 $mx · 今天 $today/$mx）\n· 匹配时对手会看到“钻石专属独角兽登场！”\n· 排行榜上名字变彩虹色\n· 非卖品：💎 钻石（${min} 分）起免费装备",
        es = "🌈 ¡Bendición arcoíris!\n· 💰 +$c por victoria (máx. $mx al día · hoy $today/$mx)\n· Tu rival verá el aviso del unicornio\n· Nombre arcoíris en la clasificación\n· No se vende: gratis desde 💎 Diamante (${min} pts)",
        fr = "🌈 Bénédiction arc-en-ciel !\n· 💰 +$c par victoire (max $mx par jour · aujourd’hui $today/$mx)\n· L’adversaire voit l’arrivée de la licorne\n· Pseudo arc-en-ciel au classement\n· Pas à vendre : gratuit dès 💎 Diamant (${min} pts)",
        de = "🌈 Regenbogensegen!\n· 💰 +$c pro Sieg (max. $mx pro Tag · heute $today/$mx)\n· Gegner sehen: Diamant-Einhorn erscheint\n· Regenbogenname in der Bestenliste\n· Nicht käuflich: gratis ab 💎 Diamant (${min} Pkt)",
        pt = "🌈 Bênção arco-íris!\n· 💰 +$c por vitória (máx. $mx por dia · hoje $today/$mx)\n· O rival vê o aviso do unicórnio\n· Nome arco-íris no ranking\n· Não vende: grátis a partir de 💎 Diamante (${min} pts)",
        ru = "🌈 Радужное благословение!\n· 💰 +$c за победу (макс. $mx в день · сегодня $today/$mx)\n· Соперник увидит появление единорога\n· Радужное имя в рейтинге\n· Не продаётся: бесплатно с 💎 Алмаза (${min} очк.)",
        ja = "🌈 にじの祝福！\n· 勝つたびに 💰 +$c（1日最大$mx · 今日 $today/$mx）\n· マッチすると相手に「ダイヤ専用ユニコーン登場！」\n· ランキングで名前が虹色\n· 非売品：💎 ダイヤ（${min}点）から無料で装備", th = "🌈 พรสายรุ้ง!\n· 💰 +${c} ต่อการชนะ (สูงสุด ${mx} ต่อวัน · วันนี้ ${today}/${mx})\n· คู่แข่งจะเห็น \"ยูนิคอร์นเฉพาะระดับเพชรปรากฏ!\"\n· ชื่อสีรุ้งในกระดานอันดับ · พลุรุ้งและดาวเมื่อชนะ\n· ไม่ขาย: ฟรีตั้งแต่ 💎 เพชร (${min} แต้ม)\n· จับคู่สุ่มและแข่งเพื่อนแบบนับแต้ม", vi = "🌈 Phước lành cầu vồng!\n· 💰 +${c} mỗi trận thắng (tối đa ${mx} mỗi ngày · hôm nay ${today}/${mx})\n· Đối thủ thấy \"Kỳ lân chỉ dành cho Kim cương xuất hiện!\"\n· Tên cầu vồng trên bảng xếp hạng · pháo hoa cầu vồng & sao khi thắng\n· Không bán: miễn phí từ 💎 Kim cương (${min} điểm)\n· Trận ngẫu nhiên & đấu bạn bè tính điểm", id = "🌈 Berkah pelangi!\n· 💰 +${c} per menang (maks ${mx} sehari · hari ini ${today}/${mx})\n· Lawan melihat \"Unicorn khusus Berlian muncul!\"\n· Nama pelangi di papan peringkat · kembang api pelangi & bintang saat menang\n· Tidak dijual: gratis mulai 💎 Berlian (${min} poin)\n· Laga acak & tanding teman berpoin", hi = "🌈 इंद्रधनुषी आशीर्वाद!\n· हर जीत पर 💰 +${c} (दिन में अधिकतम ${mx} · आज ${today}/${mx})\n· विरोधी को दिखेगा \"सिर्फ़ डायमंड वाला यूनिकॉर्न आया!\"\n· लीडरबोर्ड पर इंद्रधनुषी नाम · जीतने पर इंद्रधनुष और तारों की आतिशबाज़ी\n· बिक्री के लिए नहीं: 💎 डायमंड (${min} अंक) से मुफ़्त\n· रैंडम और अंकों वाले दोस्त मैच", ar = "🌈 بركة قوس قزح!\n· 💰 +${c} لكل فوز (حتى ${mx} يوميًا · اليوم ${today}/${mx})\n· يرى الخصوم \"ظهر وحيد القرن الخاص بالماس!\"\n· اسم بألوان قوس قزح في لوحة المتصدرين · ألعاب نارية من قوس قزح ونجوم عند الفوز\n· ليس للبيع: مجاني من رتبة 💎 الماس (${min} نقطة)\n· المباريات العشوائية ومباريات الأصدقاء بنقاط", tw = "🌈 彩虹祝福！\n· 每勝 💰 +${c}（每天最多 ${mx} · 今天 ${today}/${mx}）\n· 配對時對手會看到「鑽石專屬獨角獸登場！」\n· 排行榜上名字變彩虹色\n· 非賣品：💎 鑽石（${min} 分）起免費裝備")
}

/** 🛡️ 기사 햄스터 상점 설명: 오늘 방패를 썼는지 */
private fun knightDesc(p: com.bubble.game.data.Profile): String {
    val used = p.knightDay == OnlineRepository.today()
    val ko = if (used) "오늘은 이미 막았어요 (내일 다시 충전)" else "오늘 방패 준비 완료"
    val en = if (used) "already used today (recharges tomorrow)" else "shield ready today"
    return tr("🛡️ 기사의 방패!\n· 하루 첫 패배는 점수가 안 깎여요 (하루 1번)\n· 랜덤 매칭·점수 걸린 친구 대전 · $ko\n· 이기는 데는 영향 없음 · 영구",
        "🛡️ Knight's shield!\n· Your first loss of the day costs no points (once a day)\n· Random & scored friend matches · $en\n· No effect on winning · permanent",
        zh = "🛡️ 骑士之盾！\n· 每天第一次输掉不扣分（每天 1 次）\n· 随机匹配、计分好友对战 · " + (if (used) "今天已使用（明天恢复）" else "今天的盾已就绪") + "\n· 不影响胜负 · 永久",
        tw = "🛡️ 騎士之盾！\n· 每天第一次輸掉不扣分（每天 1 次）\n· 隨機配對、計分好友對戰 · " + (if (used) "今天已使用（明天恢復）" else "今天的盾已就緒") + "\n· 不影響勝負 · 永久",
        hi = "🛡️ नाइट की ढाल!\n· दिन की पहली हार पर अंक नहीं कटते (दिन में एक बार)\n· रैंडम और अंकों वाले दोस्त मैच · " + (if (used) "आज इस्तेमाल हो चुकी (कल फिर मिलेगी)" else "आज ढाल तैयार है") + "\n· जीत पर कोई असर नहीं · हमेशा के लिए",
        es = "🛡️ ¡Escudo de caballero!\n· Tu primera derrota del día no resta puntos (1 al día)\n· Partidas aleatorias y con amigos puntuadas · " + (if (used) "ya usado hoy" else "listo hoy") + "\n· Permanente",
        fr = "🛡️ Bouclier du chevalier !\n· Ta première défaite du jour ne coûte aucun point (1/jour)\n· Parties aléatoires et entre amis classées · " + (if (used) "déjà utilisé aujourd’hui" else "prêt aujourd’hui") + "\n· Permanent",
        ar = "🛡️ درع الفارس!\n· أول خسارة في اليوم بلا خسارة نقاط (مرة يوميًا)\n· المباريات العشوائية ومباريات الأصدقاء بنقاط · " + (if (used) "استُخدم اليوم (يُشحن غدًا)" else "الدرع جاهز اليوم") + "\n· لا تأثير على الفوز · دائم",
        de = "🛡️ Ritterschild!\n· Deine erste Niederlage am Tag kostet keine Punkte (1×/Tag)\n· Zufalls- und gewertete Freundesspiele · " + (if (used) "heute schon benutzt" else "heute bereit") + "\n· Dauerhaft",
        pt = "🛡️ Escudo do cavaleiro!\n· Sua primeira derrota do dia não tira pontos (1 por dia)\n· Partidas aleatórias e com amigos valendo pontos · " + (if (used) "já usado hoje" else "pronto hoje") + "\n· Permanente",
        ru = "🛡️ Щит рыцаря!\n· Первое поражение за день без потери очков (1 раз в день)\n· Случайные и рейтинговые матчи с друзьями · " + (if (used) "сегодня уже использован" else "сегодня готов") + "\n· Навсегда",
        ja = "🛡️ 騎士の盾！\n· その日最初の負けは点数が減らない（1日1回）\n· ランダムマッチ・点数ありのフレンド戦 · " + (if (used) "今日はもう使用済み" else "今日の盾は準備OK") + "\n· 勝敗には影響なし · 永久",
        th = "🛡️ โล่อัศวิน!\n· แพ้ครั้งแรกของวันไม่เสียแต้ม (วันละครั้ง)\n· จับคู่สุ่มและแข่งเพื่อนแบบนับแต้ม · " + (if (used) "วันนี้ใช้ไปแล้ว (พรุ่งนี้ชาร์จใหม่)" else "โล่พร้อมใช้วันนี้") + "\n· ไม่มีผลต่อการชนะ · ถาวร",
        vi = "🛡️ Khiên hiệp sĩ!\n· Thua lần đầu trong ngày không mất điểm (mỗi ngày một lần)\n· Trận ngẫu nhiên & đấu bạn bè tính điểm · " + (if (used) "hôm nay đã dùng (mai nạp lại)" else "khiên sẵn sàng hôm nay") + "\n· Không ảnh hưởng thắng thua · vĩnh viễn",
        id = "🛡️ Perisai ksatria!\n· Kalah pertama tiap hari tanpa kehilangan poin (sekali sehari)\n· Laga acak & tanding teman berpoin · " + (if (used) "sudah dipakai hari ini (terisi lagi besok)" else "perisai siap hari ini") + "\n· Tidak memengaruhi menang · permanen")
}

/** 🎭 변신 햄스터 상점 설명 */
private fun morphDesc(): String = tr(
    "🎭 판마다 랜덤 변신!\n· 대전이 시작되면 가진 캐릭터 중 하나로 펑! (변신 햄스터 그대로일 수도)\n· 변신한 캐릭터의 대전 효과도 그대로 (복햄이 💰 · 불꽃 💰 · 연승 리본 · 기사 방패 · 💎 유니콘)\n· 📜 출석 보너스·🧧 세뱃돈은 출석 햄스터·신년 햄스터를 장착해야 받아요\n· 캐릭터를 많이 가질수록 더 재밌어요 · 영구",
    "🎭 A random transformation every match!\n· At the start, poof! into one of the characters you own (or stays as itself)\n· That character's match effect works too (Lucky 💰 · Fire 💰 · streak ribbons · knight shield · 💎 Unicorn)\n· 📜 The check-in bonus and 🧧 New Year money still need the Check-in or New Year Hamster equipped\n· The more characters you own, the more fun · permanent",
    zh = "🎭 每局随机变身！\n· 开局时变成你拥有的角色之一（也可能保持原样）\n· 变身角色的对战效果也会生效\n· 📜 签到奖励和 🧧 压岁钱需要装备签到仓鼠或新年仓鼠\n· 角色越多越好玩 · 永久",
    es = "🎭 ¡Transformación aleatoria en cada partida!\n· Al empezar, ¡puf! se convierte en uno de tus personajes\n· El efecto de ese personaje también funciona\n· 📜 El bonus de asistencia y 🧧 el dinero de Año Nuevo requieren el Hámster asistente o el Hámster de Año Nuevo\n· Permanente",
    fr = "🎭 Transformation aléatoire à chaque partie !\n· Au début, pouf ! il devient un de tes personnages\n· L’effet de ce personnage s’applique aussi\n· 📜 Le bonus de présence et 🧧 l’argent du Nouvel An demandent le Hamster de présence ou le Hamster du Nouvel An\n· Permanent",
    de = "🎭 Zufällige Verwandlung in jedem Spiel!\n· Zu Beginn: puff! wird er zu einem deiner Charaktere\n· Dessen Spieleffekt gilt auch\n· 📜 Check-in-Bonus und 🧧 Neujahrsgeld brauchen den Check-in-Hamster bzw. Neujahrshamster\n· Dauerhaft",
    pt = "🎭 Transformação aleatória a cada partida!\n· No início, puf! vira um dos seus personagens\n· O efeito desse personagem também vale\n· 📜 O bônus de presença e 🧧 o dinheiro de Ano Novo exigem o Hamster da presença ou o Hamster de Ano Novo\n· Permanente",
    ru = "🎭 Случайное превращение в каждом матче!\n· В начале — пуф! — превращается в одного из ваших персонажей\n· Эффект этого персонажа тоже работает\n· 📜 Бонус за вход и 🧧 новогодние — только с Хомяком-отметкой или Новогодним хомяком\n· Навсегда",
    ja = "🎭 毎試合ランダムにへんしん！\n· 対戦が始まると持っているキャラのどれかにポン！（そのままのことも）\n· へんしんしたキャラの対戦効果もそのまま\n· 📜 出席ボーナス・🧧 お年玉はしゅっせきハムスター・おしょうがつハムスターを装備したときだけ\n· キャラが多いほど楽しい · 永久", th = "🎭 แปลงร่างสุ่มทุกแมตช์!\n· เริ่มแข่งแล้วปุ๊บ! กลายเป็นตัวละครที่คุณมี (หรืออาจเป็นตัวเดิม)\n· ได้พลังของตัวละครนั้นด้วย (นำโชค 💰 · ไฟ 💰 · ริบบิ้นชนะรวด · โล่อัศวิน · 💎 ยูนิคอร์น)\n· 📜 โบนัสเช็กอินและ 🧧 อั่งเปายังต้องใส่แฮมสเตอร์เช็กอินหรือแฮมสเตอร์ปีใหม่\n· ยิ่งมีตัวละครมาก ยิ่งสนุก · ถาวร", vi = "🎭 Biến hình ngẫu nhiên mỗi trận!\n· Đầu trận, bùm! thành một nhân vật bạn có (hoặc giữ nguyên)\n· Hiệu ứng trận của nhân vật đó cũng có (May mắn 💰 · Lửa 💰 · ruy băng chuỗi thắng · khiên hiệp sĩ · 💎 Kỳ lân)\n· 📜 Thưởng điểm danh và 🧧 lì xì vẫn cần trang bị Hamster điểm danh hoặc Hamster năm mới\n· Càng nhiều nhân vật càng vui · vĩnh viễn", id = "🎭 Berubah acak tiap laga!\n· Saat mulai, puf! jadi salah satu karakter milikmu (atau tetap seperti semula)\n· Efek laga karakter itu ikut berlaku (Hoki 💰 · Api 💰 · pita beruntun · perisai ksatria · 💎 Unicorn)\n· 📜 Bonus absen dan 🧧 angpau tetap perlu memakai Hamster Absen atau Hamster Tahun Baru\n· Makin banyak karakter, makin seru · permanen", hi = "🎭 हर मैच में अचानक रूप बदलना!\n· शुरुआत में पूफ़! आपके किसी किरदार में बदल जाता है (या वैसा ही रहता है)\n· उस किरदार का मैच असर भी चलता है (लकी 💰 · आग 💰 · जीत के रिबन · नाइट की ढाल · 💎 यूनिकॉर्न)\n· 📜 हाज़िरी बोनस और 🧧 नववर्ष उपहार के लिए हाज़िरी हैम्स्टर या नववर्ष हैम्स्टर लगा होना ज़रूरी है\n· जितने ज़्यादा किरदार, उतना ज़्यादा मज़ा · हमेशा के लिए", ar = "🎭 تحوّل عشوائي في كل مباراة!\n· في البداية، بوف! يتحول إلى إحدى الشخصيات التي تملكها (أو يبقى كما هو)\n· يعمل تأثير تلك الشخصية في المباراة أيضًا (الحظ 💰 · النار 💰 · أشرطة الانتصارات · درع الفارس · 💎 وحيد القرن)\n· 📜 مكافأة الحضور و🧧 عيدية رأس السنة لا تزالان تحتاجان هامستر الحضور أو هامستر رأس السنة مجهّزًا\n· كلما زادت شخصياتك زادت المتعة · دائم", tw = "🎭 每局隨機變身！\n· 開局時變成你擁有的角色之一（也可能保持原樣）\n· 變身角色的對戰效果也會生效\n· 📜 簽到獎勵和 🧧 壓歲錢需要裝備簽到倉鼠或新年倉鼠\n· 角色越多越好玩 · 永久",
)

/** 🐰 연승 토끼 상점 설명: 연승 보상 숫자 + 지금 연승 + 오늘 받은 양 */
private fun rabbitDesc(p: com.bubble.game.data.Profile): String {
    val today = if (p.rabbitDay == OnlineRepository.today()) p.rabbitCoins else 0
    val mx = Shop.RABBIT_DAILY_MAX
    val a = Shop.RABBIT_3_COINS
    val b = Shop.RABBIT_5_COINS
    val c = Shop.RABBIT_MORE_COINS
    val n = p.winStreak
    return tr("🚩 연승할수록 💰 보상!\n· 3연승 +$a · 5연승 +$b · 6연승부터 이길 때마다 +$c\n· 지면 연승이 처음부터 (다시 3연승하면 또 +$a)\n· 하루 최대 $mx (오늘 $today/$mx)\n· 연승 햄스터로 이길 때만 리본이 하나씩, 5연승이면 금빛 리본\n· 랜덤 매칭·점수 걸린 친구 대전·AI 대전 · 지금 ${n}연승",
        "🚩 Win streaks pay 💰!\n· 3 wins +$a · 5 wins +$b · from 6, +$c per win\n· A loss resets the streak (3 again = +$a again)\n· Max $mx a day (today $today/$mx)\n· A ribbon per win with the Streak Hamster, golden at 5\n· Random, scored friend & AI matches · streak $n",
        zh = "🚩 连胜越多 💰 越多！\n· 3连胜 +$a · 5连胜 +$b · 6连胜起每胜 +$c\n· 输了连胜重来（再3连胜又 +$a）\n· 每天最多 $mx（今天 $today/$mx）\n· 每胜一个蝴蝶结，5连胜变金色\n· 随机匹配、计分好友和 AI 对战 · 当前 ${n} 连胜",
        es = "🚩 ¡Las rachas dan 💰!\n· 3 seguidas +$a · 5 seguidas +$b · desde 6, +$c por victoria\n· Perder reinicia la racha\n· Máx. $mx al día (hoy $today/$mx)\n· Un lazo por victoria, dorados a las 5 · racha $n",
        fr = "🚩 Les séries rapportent 💰 !\n· 3 victoires +$a · 5 victoires +$b · dès 6, +$c par victoire\n· Une défaite remet la série à zéro\n· Max $mx par jour (aujourd’hui $today/$mx)\n· Un ruban par victoire, dorés à 5 · série $n",
        de = "🚩 Siegesserien bringen 💰!\n· 3 Siege +$a · 5 Siege +$b · ab 6 +$c pro Sieg\n· Eine Niederlage setzt die Serie zurück\n· Max. $mx pro Tag (heute $today/$mx)\n· Eine Schleife pro Sieg, golden ab 5 · Serie $n",
        pt = "🚩 Sequências dão 💰!\n· 3 vitórias +$a · 5 vitórias +$b · a partir de 6, +$c por vitória\n· Perder zera a sequência\n· Máx. $mx por dia (hoje $today/$mx)\n· Um laço por vitória, dourados aos 5 · sequência $n",
        ru = "🚩 Серии побед дают 💰!\n· 3 победы +$a · 5 побед +$b · с 6-й +$c за победу\n· Поражение обнуляет серию\n· Макс. $mx в день (сегодня $today/$mx)\n· Бантик за победу, золотые на 5 · серия $n",
        ja = "🚩 連勝するほど 💰！\n· 3連勝 +$a · 5連勝 +$b · 6連勝からは勝つたびに +$c\n· 負けると連勝はリセット（また3連勝で +$a）\n· 1日最大$mx（今日 $today/$mx）\n· 連勝ごとにリボン、5連勝で金色 · 今${n}連勝", th = "🚩 ชนะติดต่อกันได้ 💰!\n· 3 ชนะ +${a} · 5 ชนะ +${b} · ตั้งแต่ 6 ได้ +${c} ต่อการชนะ\n· แพ้แล้วนับใหม่ (ครบ 3 อีกครั้ง = +${a} อีก)\n· สูงสุด ${mx} ต่อวัน (วันนี้ ${today}/${mx})\n· ได้ริบบิ้นทุกครั้งที่ชนะด้วยแฮมสเตอร์ชนะรวด เป็นสีทองที่ 5\n· จับคู่สุ่ม แข่งเพื่อนแบบนับแต้ม และ AI · ชนะรวด ${n}", vi = "🚩 Thắng liên tiếp có 💰!\n· 3 trận +${a} · 5 trận +${b} · từ 6, +${c} mỗi trận\n· Thua là chuỗi về 0 (đủ 3 lại = +${a} lại)\n· Tối đa ${mx} mỗi ngày (hôm nay ${today}/${mx})\n· Mỗi trận thắng với Hamster chuỗi thắng được 1 ruy băng, vàng ở trận 5\n· Trận ngẫu nhiên, bạn bè tính điểm & AI · chuỗi ${n}", id = "🚩 Menang beruntun dapat 💰!\n· 3 menang +${a} · 5 menang +${b} · mulai 6, +${c} per menang\n· Kalah mengulang beruntun (3 lagi = +${a} lagi)\n· Maks ${mx} sehari (hari ini ${today}/${mx})\n· Pita per menang dengan Hamster Beruntun, emas di 5\n· Laga acak, teman berpoin & AI · beruntun ${n}", hi = "🚩 लगातार जीत पर 💰!\n· 3 जीत +${a} · 5 जीत +${b} · 6 से हर जीत पर +${c}\n· हारने पर सिलसिला रीसेट (फिर 3 = फिर +${a})\n· दिन में अधिकतम ${mx} (आज ${today}/${mx})\n· जीत हैम्स्टर के साथ हर जीत पर एक रिबन, 5 पर सुनहरा\n· रैंडम, अंकों वाले दोस्त और AI मैच · सिलसिला ${n}", ar = "🚩 الانتصارات المتتالية تمنح 💰!\n· 3 انتصارات +${a} · 5 انتصارات +${b} · من 6، +${c} لكل فوز\n· الخسارة تعيد السلسلة (3 مجددًا = +${a} مجددًا)\n· حتى ${mx} يوميًا (اليوم ${today}/${mx})\n· شريط مع كل فوز مع هامستر الانتصارات، ذهبي عند 5\n· المباريات العشوائية ومباريات الأصدقاء بنقاط والذكاء الاصطناعي · السلسلة ${n}", tw = "🚩 連勝越多 💰 越多！\n· 3連勝 +${a} · 5連勝 +${b} · 6連勝起每勝 +${c}\n· 輸了連勝重來（再3連勝又 +${a}）\n· 每天最多 ${mx}（今天 ${today}/${mx}）\n· 每勝一個蝴蝶結，5連勝變金色\n· 隨機配對、計分好友和 AI 對戰 · 當前 ${n} 連勝")
}

/**
 * 결과 화면 💰 정리 (이겨도 져도): 이번 판에 캐릭터로 받은 💰 [inGame]과,
 * 승리 보상(토끼·유니콘) [winBonus]까지 합친 총액.
 */
@Composable
private fun CoinSummary(skin: Animal?, inGame: Int, winBonus: Int) {
    if (inGame <= 0 && winBonus <= 0) return
    if (inGame > 0) {
        val who = skin?.label ?: tr("내 캐릭터", "your character", zh = "我的角色", es = "tu personaje", fr = "ton perso", de = "deinem Charakter", pt = "seu personagem", ru = "персонаж", ja = "キャラ", th = "ตัวละครของคุณ", vi = "nhân vật của bạn", id = "karaktermu", hi = "आपका किरदार", ar = "شخصيتك", tw = "我的角色")
        Text(
            tr("💰 이번 판 $who 효과로 +$inGame", "💰 +$inGame this game from $who", zh = "💰 本局 $who 效果 +$inGame", es = "💰 +$inGame en esta partida con $who",
                fr = "💰 +$inGame cette partie grâce à $who", de = "💰 +$inGame in dieser Partie durch $who", pt = "💰 +$inGame nesta partida com $who",
                ru = "💰 +$inGame за партию: $who", ja = "💰 この対戦で${who}の効果 +$inGame", th = "💰 +${inGame} ในเกมนี้จาก ${who}", vi = "💰 +${inGame} trận này từ ${who}", id = "💰 +${inGame} di laga ini dari ${who}", hi = "💰 इस गेम में ${who} से +${inGame}", ar = "💰 +${inGame} في هذه المباراة من ${who}", tw = "💰 本局 ${who} 效果 +${inGame}"),
            fontSize = 16.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, color = Color(0xFFC77700),
            modifier = Modifier
                .padding(top = 6.dp)
                .background(Color(0xFFFFF3C4), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
    // 여러 곳에서 받았으면 총액도
    if (inGame > 0 && winBonus > 0) {
        Text(
            tr("💰 이번 판 총 +${inGame + winBonus}", "💰 Total this game +${inGame + winBonus}", zh = "💰 本局合计 +${inGame + winBonus}", es = "💰 Total de la partida +${inGame + winBonus}",
                fr = "💰 Total de la partie +${inGame + winBonus}", de = "💰 Gesamt in dieser Partie +${inGame + winBonus}", pt = "💰 Total da partida +${inGame + winBonus}",
                ru = "💰 Всего за партию +${inGame + winBonus}", ja = "💰 この対戦の合計 +${inGame + winBonus}", th = "💰 รวมเกมนี้ +${inGame + winBonus}", vi = "💰 Tổng trận này +${inGame + winBonus}", id = "💰 Total laga ini +${inGame + winBonus}", hi = "💰 इस गेम में कुल +${inGame + winBonus}", ar = "💰 المجموع في هذه المباراة +${inGame + winBonus}", tw = "💰 本局合計 +${inGame + winBonus}"),
            fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFFC77700), modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** 🦄 결과 화면: 무지개 축복 💰 (무지개색으로 흐르는 글자) */
@Composable
private fun UnicornResult(coins: Int) {
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(700); com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.COIN_UNICORN) }
    val t = rememberInfiniteTransition(label = "uni")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2_400, easing = androidx.compose.animation.core.LinearEasing)), label = "x")
    Text(
        tr("🦄 무지개 축복 💰+$coins!", "🦄 Rainbow blessing 💰+$coins!", zh = "🦄 彩虹祝福 💰+$coins！", es = "🦄 ¡Bendición arcoíris 💰+$coins!",
            fr = "🦄 Bénédiction arc-en-ciel 💰+$coins !", de = "🦄 Regenbogensegen 💰+$coins!", pt = "🦄 Bênção arco-íris 💰+$coins!",
            ru = "🦄 Радужное благословение 💰+$coins!", ja = "🦄 にじの祝福 💰+$coins！", th = "🦄 พรสายรุ้ง 💰+${coins}!", vi = "🦄 Phước lành cầu vồng 💰+${coins}!", id = "🦄 Berkah pelangi 💰+${coins}!", hi = "🦄 इंद्रधनुषी आशीर्वाद 💰+${coins}!", ar = "🦄 بركة قوس قزح 💰+${coins}!", tw = "🦄 彩虹祝福 💰+${coins}！"),
        style = androidx.compose.ui.text.TextStyle(
            brush = Brush.linearGradient(rainbowText, start = androidx.compose.ui.geometry.Offset(x * 600f - 300f, 0f), end = androidx.compose.ui.geometry.Offset(x * 600f, 0f), tileMode = androidx.compose.ui.graphics.TileMode.Mirror),
            fontSize = 17.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
        ),
        modifier = Modifier
            .padding(top = 6.dp)
            .background(Color(0xFFF6EEFF), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** 무지개 글자색 (진하게: 흰 바탕에서 읽히게) */
internal val rainbowText = listOf(Color(0xFFE5397A), Color(0xFFE07A00), Color(0xFF2E9E4F), Color(0xFF2B7FD6), Color(0xFF7B4BD8))

/** 🚩 결과 화면: 연승 보상 또는 다음 보상 안내 */
@Composable
private fun RabbitResult(streak: Int, coins: Int) {
    LaunchedEffect(coins) { if (coins > 0) { kotlinx.coroutines.delay(700); com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.COIN_RABBIT) } }
    val text = when {
        coins > 0 -> tr("🚩 ${streak}연승 보상 💰+$coins!", "🚩 $streak-win streak reward 💰+$coins!", zh = "🚩 ${streak}连胜奖励 💰+$coins！",
            es = "🚩 ¡Premio por $streak seguidas 💰+$coins!", fr = "🚩 Récompense $streak victoires 💰+$coins !", de = "🚩 $streak Siege in Folge 💰+$coins!",
            pt = "🚩 Prêmio por $streak seguidas 💰+$coins!", ru = "🚩 Награда за $streak побед подряд 💰+$coins!", ja = "🚩 ${streak}連勝ボーナス 💰+$coins！", th = "🚩 รางวัลชนะรวด ${streak} ครั้ง 💰+${coins}!", vi = "🚩 Thưởng chuỗi ${streak} trận thắng 💰+${coins}!", id = "🚩 Hadiah ${streak} menang beruntun 💰+${coins}!", hi = "🚩 लगातार ${streak} जीत का इनाम 💰+${coins}!", ar = "🚩 مكافأة ${streak} انتصارات متتالية 💰+${coins}!", tw = "🚩 ${streak}連勝獎勵 💰+${coins}！")
        streak < 3 -> tr("🚩 ${streak}연승! 3연승이면 💰+${Shop.RABBIT_3_COINS}", "🚩 $streak in a row! 3 wins = 💰+${Shop.RABBIT_3_COINS}",
            zh = "🚩 ${streak}连胜！3连胜 💰+${Shop.RABBIT_3_COINS}", es = "🚩 ¡$streak seguidas! 3 = 💰+${Shop.RABBIT_3_COINS}", fr = "🚩 $streak d’affilée ! 3 = 💰+${Shop.RABBIT_3_COINS}",
            de = "🚩 $streak in Folge! 3 = 💰+${Shop.RABBIT_3_COINS}", pt = "🚩 $streak seguidas! 3 = 💰+${Shop.RABBIT_3_COINS}", ru = "🚩 $streak подряд! 3 = 💰+${Shop.RABBIT_3_COINS}", ja = "🚩 ${streak}連勝！3連勝で 💰+${Shop.RABBIT_3_COINS}", th = "🚩 ชนะรวด ${streak}! ชนะ 3 = 💰+${Shop.RABBIT_3_COINS}", vi = "🚩 Thắng ${streak} liên tiếp! 3 trận = 💰+${Shop.RABBIT_3_COINS}", id = "🚩 ${streak} beruntun! 3 menang = 💰+${Shop.RABBIT_3_COINS}", hi = "🚩 लगातार ${streak}! 3 जीत = 💰+${Shop.RABBIT_3_COINS}", ar = "🚩 ${streak} على التوالي! 3 انتصارات = 💰+${Shop.RABBIT_3_COINS}", tw = "🚩 ${streak}連勝！3連勝 💰+${Shop.RABBIT_3_COINS}")
        streak == 4 -> tr("🚩 4연승! 한 번 더 이기면 💰+${Shop.RABBIT_5_COINS}", "🚩 4 in a row! One more win = 💰+${Shop.RABBIT_5_COINS}",
            zh = "🚩 4连胜！再赢一次 💰+${Shop.RABBIT_5_COINS}", es = "🚩 ¡4 seguidas! Una más = 💰+${Shop.RABBIT_5_COINS}", fr = "🚩 4 d’affilée ! Encore une = 💰+${Shop.RABBIT_5_COINS}",
            de = "🚩 4 in Folge! Noch einer = 💰+${Shop.RABBIT_5_COINS}", pt = "🚩 4 seguidas! Mais uma = 💰+${Shop.RABBIT_5_COINS}", ru = "🚩 4 подряд! Ещё одна = 💰+${Shop.RABBIT_5_COINS}", ja = "🚩 4連勝！あと1勝で 💰+${Shop.RABBIT_5_COINS}", th = "🚩 ชนะรวด 4! ชนะอีก 1 = 💰+${Shop.RABBIT_5_COINS}", vi = "🚩 Thắng 4 liên tiếp! Thêm 1 trận = 💰+${Shop.RABBIT_5_COINS}", id = "🚩 4 beruntun! Menang sekali lagi = 💰+${Shop.RABBIT_5_COINS}", hi = "🚩 लगातार 4! एक और जीत = 💰+${Shop.RABBIT_5_COINS}", ar = "🚩 4 على التوالي! فوز آخر = 💰+${Shop.RABBIT_5_COINS}", tw = "🚩 4連勝！再贏一次 💰+${Shop.RABBIT_5_COINS}")
        else -> tr("🚩 ${streak}연승! 오늘 연승 보상은 다 받았어요 (최대 💰${Shop.RABBIT_DAILY_MAX})", "🚩 $streak in a row! Today's streak rewards are maxed (💰${Shop.RABBIT_DAILY_MAX})",
            zh = "🚩 ${streak}连胜！今天的连胜奖励已领满（💰${Shop.RABBIT_DAILY_MAX}）", es = "🚩 ¡$streak seguidas! Premios de hoy al máximo", fr = "🚩 $streak d’affilée ! Récompenses du jour au max",
            de = "🚩 $streak in Folge! Tagesmaximum erreicht", pt = "🚩 $streak seguidas! Prêmios de hoje no máximo", ru = "🚩 $streak подряд! Лимит наград на сегодня", ja = "🚩 ${streak}連勝！今日の連勝ボーナスは上限です", th = "🚩 ชนะรวด ${streak}! รางวัลชนะรวดวันนี้เต็มแล้ว (💰${Shop.RABBIT_DAILY_MAX})", vi = "🚩 Thắng ${streak} liên tiếp! Thưởng chuỗi hôm nay đã đầy (💰${Shop.RABBIT_DAILY_MAX})", id = "🚩 ${streak} beruntun! Hadiah beruntun hari ini sudah maksimal (💰${Shop.RABBIT_DAILY_MAX})", hi = "🚩 लगातार ${streak}! आज के सिलसिला इनाम पूरे (💰${Shop.RABBIT_DAILY_MAX})", ar = "🚩 ${streak} على التوالي! بلغت مكافآت اليوم حدّها (💰${Shop.RABBIT_DAILY_MAX})", tw = "🚩 ${streak}連勝！今天的連勝獎勵已領滿（💰${Shop.RABBIT_DAILY_MAX}）")
    }
    Text(
        text, fontSize = if (coins > 0) 17.sp else 14.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
        color = if (coins > 0) Color(0xFFC77700) else Ui.primaryDark,
        modifier = Modifier
            .padding(top = 6.dp)
            .background(if (coins > 0) Color(0xFFFFF3C4) else Color(0xFFFFE6F2), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** 💰 복냥이 상점 설명: 확률·하루 최대를 숫자 그대로 표시 (확률 정보 공개) + 오늘 받은 양 */
private fun luckyDesc(p: com.bubble.game.data.Profile): String {
    val today = if (p.luckyDay == OnlineRepository.today()) p.luckyCoins else 0
    val pct = Shop.LUCKY_CHANCE_PCT
    val max = Shop.LUCKY_DAILY_MAX
    return tr(
        "💰 상대를 공격할 때마다 ${pct}% 확률로 상점 포인트 +1\n(하루 최대 $max · 오늘 $today/$max) · 이기면 금화 폭죽 · 영구 캐릭터",
        "💰 Each attack has a ${pct}% chance to give +1 shop point\n(max $max a day · today $today/$max) · gold-coin fireworks when you win · permanent",
        zh = "💰 每次攻击有 ${pct}% 概率获得 1 商店积分\n（每天最多 $max · 今天 $today/$max）· 获胜时金币烟花 · 永久",
        es = "💰 Cada ataque tiene un ${pct}% de dar +1 punto de tienda\n(máx. $max al día · hoy $today/$max) · fuegos de monedas de oro al ganar · permanente",
        fr = "💰 Chaque attaque a ${pct}% de chances de donner +1 point boutique\n(max $max par jour · aujourd’hui $today/$max) · feux de pièces d’or à la victoire · permanent",
        de = "💰 Jeder Angriff: ${pct}% Chance auf +1 Shop-Punkt\n(max. $max pro Tag · heute $today/$max) · Goldmünzen-Feuerwerk beim Sieg · dauerhaft",
        pt = "💰 Cada ataque tem ${pct}% de chance de dar +1 ponto da loja\n(máx. $max por dia · hoje $today/$max) · fogos de moedas de ouro ao vencer · permanente",
        ru = "💰 Каждая атака: ${pct}% шанс +1 очко магазина\n(макс. $max в день · сегодня $today/$max) · салют из золотых монет при победе · навсегда",
        ja = "💰 攻撃するたびに${pct}%の確率でショップポイント+1\n（1日最大$max · 今日 $today/$max）· 勝つと金貨の花火 · 永久", th = "💰 ทุกการโจมตีมีโอกาส ${pct}% ได้ +1 แต้มร้านค้า\n(สูงสุด ${max} ต่อวัน · วันนี้ ${today}/${max}) · พลุเหรียญทองเมื่อชนะ · ถาวร", vi = "💰 Mỗi đòn tấn công có ${pct}% cơ hội được +1 điểm cửa hàng\n(tối đa ${max} mỗi ngày · hôm nay ${today}/${max}) · pháo hoa đồng vàng khi thắng · vĩnh viễn", id = "💰 Tiap serangan berpeluang ${pct}% memberi +1 poin toko\n(maks ${max} sehari · hari ini ${today}/${max}) · kembang api koin emas saat menang · permanen", hi = "💰 हर हमले पर ${pct}% संभावना कि +1 शॉप पॉइंट मिले\n(दिन में अधिकतम ${max} · आज ${today}/${max}) · जीतने पर सोने के सिक्कों की आतिशबाज़ी · हमेशा के लिए", ar = "💰 لكل هجوم فرصة ${pct}% لمنح +1 من نقاط المتجر\n(حتى ${max} يوميًا · اليوم ${today}/${max}) · ألعاب نارية بعملات ذهبية عند الفوز · دائم", tw = "💰 每次攻擊有 ${pct}% 概率獲得 1 商店積分\n（每天最多 ${max} · 今天 ${today}/${max}）· 獲勝時金幣煙火 · 永久",
    )
}

/** "⏰ 가입 후 7일 한정 · N일 M시간 남음" */
private fun firstBuyLeftText(ms: Long): String {
    val h = (ms / 3_600_000L).coerceAtLeast(0)
    val d = h / 24
    val hh = h % 24
    val m = (ms / 60_000L) % 60
    return when {
        d > 0 -> tr("⏰ 가입 후 7일 한정 · ${d}일 ${hh}시간 남음", "⏰ First 7 days only · ${d}d ${hh}h left", zh = "⏰ 注册后 7 天内有效 · 剩 ${d} 天 ${hh} 小时",
            es = "⏰ Solo los 7 primeros días · quedan ${d} d ${hh} h", fr = "⏰ 7 premiers jours seulement · encore ${d} j ${hh} h",
            de = "⏰ Nur in den ersten 7 Tagen · noch ${d} T ${hh} Std", pt = "⏰ Só nos 7 primeiros dias · faltam ${d} d ${hh} h",
            ru = "⏰ Только первые 7 дней · осталось ${d} д ${hh} ч", ja = "⏰ 登録から7日間限定 · 残り${d}日${hh}時間", th = "⏰ เฉพาะ 7 วันแรก · เหลือ ${d} วัน ${hh} ชม.", vi = "⏰ Chỉ 7 ngày đầu · còn ${d} ngày ${hh} giờ", id = "⏰ Hanya 7 hari pertama · sisa ${d} hr ${hh} j", hi = "⏰ सिर्फ़ पहले 7 दिन · ${d} दिन ${hh} घंटे बाकी", ar = "⏰ أول 7 أيام فقط · باقي ${d} ي ${hh} س", tw = "⏰ 註冊後 7 天內有效 · 剩 ${d} 天 ${hh} 小時")
        else -> tr("⏰ 가입 후 7일 한정 · ${hh}시간 ${m}분 남음!", "⏰ First 7 days only · ${hh}h ${m}m left!", zh = "⏰ 注册后 7 天内有效 · 剩 ${hh} 小时 ${m} 分！",
            es = "⏰ Solo los 7 primeros días · ¡quedan ${hh} h ${m} min!", fr = "⏰ 7 premiers jours seulement · plus que ${hh} h ${m} min !",
            de = "⏰ Nur in den ersten 7 Tagen · noch ${hh} Std ${m} Min!", pt = "⏰ Só nos 7 primeiros dias · faltam ${hh} h ${m} min!",
            ru = "⏰ Только первые 7 дней · осталось ${hh} ч ${m} мин!", ja = "⏰ 登録から7日間限定 · 残り${hh}時間${m}分！", th = "⏰ เฉพาะ 7 วันแรก · เหลือ ${hh} ชม. ${m} นาที!", vi = "⏰ Chỉ 7 ngày đầu · còn ${hh} giờ ${m} phút!", id = "⏰ Hanya 7 hari pertama · sisa ${hh} j ${m} m!", hi = "⏰ सिर्फ़ पहले 7 दिन · ${hh} घंटे ${m} मिनट बाकी!", ar = "⏰ أول 7 أيام فقط · باقي ${hh} س ${m} د!", tw = "⏰ 註冊後 7 天內有效 · 剩 ${hh} 小時 ${m} 分！")
    }
}

/** 상점 맨 위: 포인트 충전 (구글 플레이 또는 원스토어 결제). 100 · 500 · 1000 · 2000점 */
@Composable
private fun PointsCard(vm: AppViewModel) {
    val prices by vm.billing.prices.collectAsState()
    val lobby by vm.lobby.collectAsState()
    // 첫 구매 2배는 가입 후 7일 동안만 (남은 시간 표시)
    val firstBuyLeft = OnlineRepository.firstBuyLeftMs(lobby.profile)
    val firstBuy = firstBuyLeft != null
    val activity = LocalContext.current as Activity
    SoftCard {
        Text(
            tr("💰 포인트 충전", "💰 Get points", zh = "💰 充值积分", hi = "💰 अंक खरीदें", es = "💰 Conseguir puntos",
                fr = "💰 Obtenir des points", ar = "💰 احصل على نقاط", de = "💰 Punkte kaufen", pt = "💰 Comprar pontos",
                ru = "💰 Купить очки", ja = "💰 ポイント購入", th = "💰 เติมแต้ม", vi = "💰 Nạp điểm", id = "💰 Isi poin", tw = "💰 儲值積分"),
            fontWeight = FontWeight.Black, fontSize = 20.sp, color = Ui.text,
        )
        Text(
            tr("결제한 포인트는 💰 상점 포인트로 들어가요. 상점 전용이라 계급·랭킹 점수와는 별개예요.",
                "Purchased points go to 💰 shop points. They're for the shop only and don't count toward your rank or leaderboard score.",
                zh = "购买的积分会存入 💰 商店积分，仅限商店使用，不计入等级和排行榜分数。",
                hi = "खरीदे गए पॉइंट 💰 शॉप पॉइंट में जाते हैं। ये सिर्फ़ दुकान के लिए हैं, रैंक या लीडरबोर्ड स्कोर में नहीं गिने जाते।",
                es = "Los puntos comprados van a 💰 puntos de tienda. Solo sirven en la tienda y no cuentan para tu rango ni la clasificación.",
                fr = "Les points achetés vont dans les 💰 points boutique. Ils servent uniquement en boutique et ne comptent ni pour le rang ni pour le classement.",
                ar = "تذهب النقاط المشتراة إلى 💰 نقاط المتجر. وهي للمتجر فقط ولا تُحتسب في الرتبة أو لوحة المتصدرين.",
                de = "Gekaufte Punkte landen als 💰 Shop-Punkte. Sie gelten nur im Shop und zählen nicht für Rang oder Bestenliste.",
                pt = "Os pontos comprados vão para 💰 pontos da loja. São só para a loja e não contam para rank ou ranking.",
                ru = "Купленные очки идут в 💰 очки магазина. Они только для магазина и не влияют на ранг и рейтинг.",
                ja = "購入したポイントは 💰 ショップポイントになります。ショップ専用で、ランクやランキングのスコアには入りません。", th = "แต้มที่ซื้อจะเข้า 💰 แต้มร้านค้า ใช้ได้แค่ในร้านค้า ไม่นับรวมระดับหรือคะแนนในกระดานอันดับ", vi = "Điểm mua sẽ vào 💰 điểm cửa hàng. Chỉ dùng trong cửa hàng, không tính vào hạng hay điểm xếp hạng.", id = "Poin yang dibeli masuk ke 💰 poin toko. Hanya untuk toko, tidak dihitung ke pangkat atau skor peringkat.", tw = "購買的積分會存入 💰 商店積分，僅限商店使用，不計入等級和排行榜分數。"),
            fontSize = 12.sp, color = Ui.text.copy(alpha = 0.75f), lineHeight = 17.sp,
        )
        if (firstBuy) {
            Spacer(Modifier.height(6.dp))
            Text(
                tr("🎁 첫 구매 2배! 처음 충전하는 포인트는 두 배로 드려요", "🎁 First purchase x2! Your first top-up is doubled",
                    zh = "🎁 首充双倍！第一次充值的积分翻倍", hi = "🎁 पहली खरीद ×2! पहली बार के अंक दोगुने",
                    es = "🎁 ¡Primera compra x2! Tu primera recarga vale el doble", fr = "🎁 Premier achat x2 ! Ta première recharge est doublée",
                    ar = "🎁 الشراء الأول ×2! أول شحن يُضاعف", de = "🎁 Erster Kauf x2! Deine erste Aufladung wird verdoppelt",
                    pt = "🎁 Primeira compra x2! Sua primeira recarga vale em dobro", ru = "🎁 Первая покупка x2! Первое пополнение удваивается",
                    ja = "🎁 初回購入2倍！最初のチャージは2倍になります", th = "🎁 ซื้อครั้งแรก x2! เติมครั้งแรกได้สองเท่า", vi = "🎁 Lần mua đầu x2! Lần nạp đầu được gấp đôi", id = "🎁 Pembelian pertama x2! Isi ulang pertama dilipatgandakan", tw = "🎁 首儲雙倍！第一次儲值的積分翻倍") + "\n" + firstBuyLeftText(firstBuyLeft ?: 0),
                fontWeight = FontWeight.Black, fontSize = 14.sp, color = Ui.danger, lineHeight = 19.sp,
                modifier = Modifier.fillMaxWidth().background(Ui.danger.copy(alpha = 0.08f), RoundedCornerShape(12.dp)).padding(8.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        BillingManager.PRODUCTS.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                row.forEach { (id, points) ->
                    Button(
                        onClick = { vm.buyPoints(activity, id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Ui.gold, contentColor = Ui.text),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "💰 " + "$points",
                                fontWeight = FontWeight.Black, fontSize = 17.sp,
                            )
                            Text(prices[id] ?: "₩$points", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            if (firstBuy) Text("🎁 → 💰 ${points * 2}", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Ui.danger)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // 🚫 광고 제거 (한 번 사면 계속)
        if (lobby.profile?.noAds == true) {
            Text(
                tr("✅ 광고 제거됨 · 전면 광고가 나오지 않아요", "✅ Ads removed · no full-screen ads", zh = "✅ 已去除广告 · 不再显示全屏广告",
                    hi = "✅ विज्ञापन हटाए गए", es = "✅ Anuncios eliminados", fr = "✅ Pubs supprimées", ar = "✅ تمت إزالة الإعلانات",
                    de = "✅ Werbung entfernt", pt = "✅ Anúncios removidos", ru = "✅ Реклама отключена", ja = "✅ 広告削除済み", th = "✅ ลบโฆษณาแล้ว · ไม่มีโฆษณาเต็มจอ", vi = "✅ Đã gỡ quảng cáo · không có quảng cáo toàn màn hình", id = "✅ Iklan dihapus · tanpa iklan layar penuh", tw = "✅ 已去除廣告 · 不再顯示全螢幕廣告"),
                fontWeight = FontWeight.Bold, color = Ui.accent, fontSize = 13.sp,
            )
        } else {
            OutlinedButton(
                onClick = { vm.buyPoints(activity, BillingManager.REMOVE_ADS) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        tr("🚫 광고 제거", "🚫 Remove ads", zh = "🚫 去除广告", hi = "🚫 विज्ञापन हटाएँ", es = "🚫 Quitar anuncios", fr = "🚫 Supprimer les pubs",
                            ar = "🚫 إزالة الإعلانات", de = "🚫 Werbung entfernen", pt = "🚫 Remover anúncios", ru = "🚫 Убрать рекламу", ja = "🚫 広告を削除", th = "🚫 ลบโฆษณา", vi = "🚫 Gỡ quảng cáo", id = "🚫 Hapus iklan", tw = "🚫 去除廣告") +
                            "  " + (prices[BillingManager.REMOVE_ADS] ?: "₩4,900"),
                        fontWeight = FontWeight.Black, color = Ui.text,
                    )
                    Text(
                        tr("한 번 사면 계속 · 게임 사이 전면 광고 없음 (원할 때 보는 보상 광고는 그대로)",
                            "One-time · no ads between games (optional reward ads stay)",
                            zh = "一次购买永久有效 · 对局间不再有全屏广告（自愿观看的奖励广告保留）",
                            es = "Pago único · sin anuncios entre partidas (los anuncios con recompensa opcionales siguen)",
                            fr = "Achat unique · plus de pubs entre les parties (les pubs récompensées facultatives restent)",
                            de = "Einmalig · keine Werbung zwischen Partien (freiwillige Belohnungs-Werbung bleibt)",
                            pt = "Compra única · sem anúncios entre partidas (anúncios opcionais com recompensa continuam)",
                            ru = "Один раз · без рекламы между играми (добровольная реклама за награду остаётся)",
                            ja = "買い切り · 対戦の合間の広告なし（任意のリワード広告は残ります）", th = "ครั้งเดียว · ไม่มีโฆษณาระหว่างเกม (โฆษณารับรางวัลแบบเลือกได้ยังอยู่)", vi = "Một lần · không quảng cáo giữa các trận (quảng cáo nhận thưởng tùy chọn vẫn còn)", id = "Sekali bayar · tanpa iklan antar laga (iklan hadiah opsional tetap ada)", hi = "एक बार · गेम के बीच विज्ञापन नहीं (अपनी मर्ज़ी के इनाम वाले विज्ञापन रहेंगे)", ar = "مرة واحدة · بلا إعلانات بين المباريات (تبقى إعلانات المكافأة الاختيارية)", tw = "一次購買永久有效 · 對局間不再有全螢幕廣告（自願觀看的獎勵廣告保留）"),
                        fontSize = 11.sp, color = Ui.text.copy(alpha = 0.7f), textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** 상점 부활물약 카드: 광고 보고 1개 받기 (하루 [OnlineRepository.POTION_ADS_PER_DAY]번) */
@Composable
private fun PotionAdButton(vm: AppViewModel, p: com.bubble.game.data.Profile) {
    val activity = LocalContext.current as Activity
    val ready by AdManager.rewardedReady.collectAsState()
    val used = if (p.potionAdDay == OnlineRepository.today()) p.potionAds else 0
    val left = (OnlineRepository.POTION_ADS_PER_DAY - used).coerceAtLeast(0)
    OutlinedButton(
        onClick = { vm.watchAdForPotion(activity) },
        enabled = ready && left > 0,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            if (left > 0) tr("📺 광고 보고 1개 받기 ($left/${OnlineRepository.POTION_ADS_PER_DAY})", "📺 Watch ad for 1 ($left/${OnlineRepository.POTION_ADS_PER_DAY})",
                zh = "📺 看广告领 1 个（$left/${OnlineRepository.POTION_ADS_PER_DAY}）", es = "📺 Mira un anuncio: 1 gratis ($left/${OnlineRepository.POTION_ADS_PER_DAY})",
                fr = "📺 Pub = 1 gratuite ($left/${OnlineRepository.POTION_ADS_PER_DAY})", de = "📺 Werbung = 1 gratis ($left/${OnlineRepository.POTION_ADS_PER_DAY})",
                pt = "📺 Anúncio = 1 grátis ($left/${OnlineRepository.POTION_ADS_PER_DAY})", ru = "📺 Реклама = 1 даром ($left/${OnlineRepository.POTION_ADS_PER_DAY})",
                ja = "📺 広告を見て1個もらう（$left/${OnlineRepository.POTION_ADS_PER_DAY}）", th = "📺 ดูโฆษณารับ 1 (${left}/${OnlineRepository.POTION_ADS_PER_DAY})", vi = "📺 Xem quảng cáo nhận 1 (${left}/${OnlineRepository.POTION_ADS_PER_DAY})", id = "📺 Tonton iklan dapat 1 (${left}/${OnlineRepository.POTION_ADS_PER_DAY})", hi = "📺 विज्ञापन देखकर 1 पाएँ (${left}/${OnlineRepository.POTION_ADS_PER_DAY})", ar = "📺 شاهد إعلانًا لتحصل على 1 (${left}/${OnlineRepository.POTION_ADS_PER_DAY})", tw = "📺 看廣告領 1 個（${left}/${OnlineRepository.POTION_ADS_PER_DAY}）")
            else tr("📺 오늘은 다 받았어요 (내일 또!)", "📺 All used today (more tomorrow!)", zh = "📺 今天已领完（明天再来！）", es = "📺 Hoy ya no quedan (¡mañana más!)",
                fr = "📺 Plus rien aujourd’hui (demain !)", de = "📺 Heute aufgebraucht (morgen wieder!)", pt = "📺 Acabou por hoje (amanhã tem mais!)",
                ru = "📺 На сегодня всё (завтра ещё!)", ja = "📺 今日はもう受け取りました（また明日！）", th = "📺 วันนี้ใช้ครบแล้ว (พรุ่งนี้มีอีก!)", vi = "📺 Hôm nay đã dùng hết (mai có thêm!)", id = "📺 Hari ini sudah habis (besok ada lagi!)", hi = "📺 आज के सब इस्तेमाल हो गए (कल और!)", ar = "📺 استُخدمت كلها اليوم (المزيد غدًا!)", tw = "📺 今天已領完（明天再來！）"),
            color = Ui.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        )
    }
}

/** 가입 환영 팝업 */
@Composable
private fun WelcomeDialog(kind: String, score: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Critter(Side.CAT, Modifier.size(72.dp), happy = true) },
        title = {
            Text(
                tr("🎉 가입을 환영해요!", "🎉 Welcome to Bubble!", zh = "🎉 欢迎加入！", hi = "🎉 स्वागत है!",
                    es = "🎉 ¡Bienvenido a Bubble!", fr = "🎉 Bienvenue dans Bubble !", ar = "🎉 أهلًا بك في Bubble!",
                    de = "🎉 Willkommen bei Bubble!", pt = "🎉 Bem-vindo ao Bubble!", ru = "🎉 Добро пожаловать в Bubble!",
                    ja = "🎉 ようこそ Bubble へ！", th = "🎉 ยินดีต้อนรับสู่ Bubble!", vi = "🎉 Chào mừng đến với Bubble!", id = "🎉 Selamat datang di Bubble!", tw = "🎉 歡迎加入！"),
                fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        },
        text = {
            Text(
                when (kind) {
                    "returning" -> tr(
                        "다시 오신 걸 환영해요! 탈퇴했던 계정이라 0점부터 시작해요.",
                        "Welcome back! This account was deleted before, so you start from 0 pts.",
                        zh = "欢迎回来！此账号曾被删除，因此从 0 分开始。",
                        hi = "वापसी पर स्वागत है! यह खाता पहले हटाया गया था, इसलिए आप 0 अंक से शुरू करेंगे।",
                        es = "¡Bienvenido de nuevo! Esta cuenta se eliminó antes, así que empiezas con 0 pts.",
                        fr = "Bon retour ! Ce compte a déjà été supprimé, tu repars donc de 0 pt.",
                        ar = "مرحبًا بعودتك! حُذف هذا الحساب من قبل، لذا ستبدأ من 0 نقطة.",
                        de = "Willkommen zurück! Dieses Konto wurde schon einmal gelöscht, daher startest du bei 0 Pkt.",
                        pt = "Bem-vindo de volta! Esta conta foi excluída antes, então você começa com 0 pts.",
                        ru = "С возвращением! Этот аккаунт уже удаляли, поэтому вы начинаете с 0 очк.",
                        ja = "おかえりなさい！以前に削除したアカウントなので0点からのスタートです。", th = "ยินดีต้อนรับกลับ! บัญชีนี้เคยถูกลบ จึงเริ่มจาก 0 แต้ม", vi = "Chào mừng trở lại! Tài khoản này từng bị xóa nên bạn bắt đầu từ 0 điểm.", id = "Selamat datang kembali! Akun ini pernah dihapus, jadi kamu mulai dari 0 poin.", tw = "歡迎回來！此帳號曾被刪除，因此從 0 分開始。",
                    )
                    "admin" -> tr(
                        "관리자 계정으로 ${score}점이 지급됐어요. 동시 접속자 수가 로비 위에 보여요.",
                        "Admin account: you got $score pts. The online player count shows at the top of the lobby.",
                        zh = "管理员账号：已获得 $score 分。大厅顶部会显示在线人数。",
                        hi = "एडमिन खाता: आपको $score अंक मिले। ऑनलाइन खिलाड़ियों की संख्या लॉबी में ऊपर दिखेगी।",
                        es = "Cuenta de administrador: recibiste $score pts. Arriba verás cuántos jugadores hay en línea.",
                        fr = "Compte administrateur : tu as reçu $score pts. Le nombre de joueurs en ligne s’affiche en haut.",
                        ar = "حساب المسؤول: حصلت على $score نقطة. يظهر عدد المتصلين أعلى الردهة.",
                        de = "Admin-Konto: Du hast $score Pkt erhalten. Oben in der Lobby siehst du, wie viele online sind.",
                        pt = "Conta de administrador: você recebeu $score pts. O número de jogadores online aparece no topo.",
                        ru = "Аккаунт администратора: начислено $score очк. Число игроков в сети видно вверху лобби.",
                        ja = "管理者アカウントとして${score}点が付与されました。ロビー上部に同時接続数が表示されます。", th = "บัญชีแอดมิน: ได้ ${score} แต้ม จำนวนผู้เล่นออนไลน์จะแสดงที่ด้านบนของล็อบบี้", vi = "Tài khoản quản trị: bạn được ${score} điểm. Số người online hiện ở đầu sảnh.", id = "Akun admin: kamu dapat ${score} poin. Jumlah pemain online tampil di atas lobi.", tw = "管理員帳號：已獲得 ${score} 分。大廳頂部會顯示線上人數。",
                    )
                    else -> tr(
                        "시작 점수 ${score}점을 드렸어요. 랜덤 매칭과 AI 대전으로 계급을 올려 보세요!",
                        "You start with $score pts. Climb the ranks in random matches and AI battles!",
                        zh = "你获得了 $score 分起始分。通过随机匹配和 AI 对战提升等级吧！",
                        hi = "आप $score अंकों से शुरू करते हैं। रैंडम मैच और AI मुकाबलों से रैंक बढ़ाइए!",
                        es = "Empiezas con $score pts. ¡Sube de rango en partidas aleatorias y contra la IA!",
                        fr = "Tu commences avec $score pts. Grimpe dans les rangs en match aléatoire et contre l’IA !",
                        ar = "تبدأ بـ $score نقطة. ارتقِ في الرتب عبر المباريات العشوائية ومعارك الذكاء الاصطناعي!",
                        de = "Du startest mit $score Pkt. Steig in Zufallsmatches und KI-Duellen im Rang auf!",
                        pt = "Você começa com $score pts. Suba de rank em partidas aleatórias e contra a IA!",
                        ru = "Вы начинаете с $score очк. Повышайте ранг в случайных матчах и боях с ИИ!",
                        ja = "スタート時に${score}点をプレゼント！ランダムマッチとAI対戦でランクを上げよう！", th = "คุณเริ่มด้วย ${score} แต้ม ไต่ระดับในจับคู่สุ่มและแข่ง AI!", vi = "Bạn bắt đầu với ${score} điểm. Leo hạng qua trận ngẫu nhiên và đấu AI!", id = "Kamu mulai dengan ${score} poin. Naik pangkat lewat laga acak dan laga AI!", tw = "你獲得了 ${score} 分起始分。透過隨機配對和 AI 對戰提升等級吧！",
                    )
                },
                textAlign = TextAlign.Center, lineHeight = 22.sp, modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss, shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
            ) {
                Text(tr("시작하기", "Let's go", zh = "开始", hi = "शुरू करें", es = "¡Vamos!", fr = "C’est parti", ar = "لنبدأ",
                    de = "Los geht’s", pt = "Vamos lá", ru = "Поехали", ja = "はじめる", th = "ไปกันเลย", vi = "Bắt đầu thôi", id = "Ayo mulai", tw = "開始"), fontWeight = FontWeight.Bold)
            }
        },
    )
}

/** 매칭 직후 VS 소개: 양쪽 나라·닉네임·계급 */
@Composable
private fun VsIntro(g: GameUi, onClose: () -> Unit) {
    // ⚔️ 매칭 성공 효과음
    LaunchedEffect(Unit) { com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.MATCH) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xF0201530))
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
            Text(
                if (g.fallbackAi) {
                    tr("상대를 찾지 못해 🤖 AI와 대결해요", "No opponent found, so you'll face 🤖 AI",
                        zh = "没有找到对手，将与 🤖 AI 对战", hi = "विरोधी नहीं मिला, इसलिए 🤖 AI से मुकाबला",
                        es = "No hubo rival, así que juegas contra 🤖 IA", fr = "Aucun adversaire trouvé : tu affrontes 🤖 l’IA",
                        ar = "لم يُعثر على خصم، لذا ستواجه 🤖 الذكاء الاصطناعي", de = "Kein Gegner gefunden, du spielst gegen 🤖 KI",
                        pt = "Nenhum rival encontrado, você vai enfrentar 🤖 IA", ru = "Соперник не найден — играете с 🤖 ИИ",
                        ja = "相手が見つからなかったので 🤖 AIと対戦します", th = "ไม่เจอคู่แข่ง จะได้เจอ 🤖 AI", vi = "Không tìm thấy đối thủ nên bạn sẽ đấu 🤖 AI", id = "Lawan tak ditemukan, jadi kamu lawan 🤖 AI", tw = "沒有找到對手，將與 🤖 AI 對戰")
                } else if (g.friend) {
                    tr("👫 친구와 대전!", "👫 Friend battle!", zh = "👫 好友对战！", es = "👫 ¡Duelo entre amigos!", fr = "👫 Duel entre amis !", de = "👫 Freundesduell!", pt = "👫 Duelo entre amigos!", ru = "👫 Бой с другом!", ja = "👫 友だちと対戦！", th = "👫 แข่งกับเพื่อน!", vi = "👫 Đấu bạn bè!", id = "👫 Tanding teman!", hi = "👫 दोस्त से मुकाबला!", ar = "👫 مباراة صديق!", tw = "👫 好友對戰！")
                } else {
                    tr("⚔️ 매칭 완료!", "⚔️ Match found!", zh = "⚔️ 匹配成功！", hi = "⚔️ मैच मिल गया!", es = "⚔️ ¡Rival encontrado!",
                        fr = "⚔️ Adversaire trouvé !", ar = "⚔️ تم العثور على خصم!", de = "⚔️ Gegner gefunden!", pt = "⚔️ Rival encontrado!",
                        ru = "⚔️ Соперник найден!", ja = "⚔️ マッチング成立！", th = "⚔️ เจอคู่แข่งแล้ว!", vi = "⚔️ Đã tìm thấy đối thủ!", id = "⚔️ Lawan ditemukan!", tw = "⚔️ 配對成功！")
                },
                fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center,
            )
            if (g.fallbackAi) {
                Spacer(Modifier.height(8.dp))
                Text(tr("😌 이 판은 져도 감점 없어요", "😌 No points lost even if you lose this one", zh = "😌 这局输了也不扣分", hi = "😌 यह गेम हारने पर भी अंक नहीं कटेंगे", es = "😌 Si pierdes esta, no pierdes puntos", fr = "😌 Même en cas de défaite, tu ne perds pas de points", ar = "😌 لن تخسر نقاطًا حتى لو خسرت هذه المباراة", de = "😌 Auch bei einer Niederlage verlierst du keine Punkte", pt = "😌 Mesmo perdendo esta, você não perde pontos", ru = "😌 Даже при поражении очки не снимут", ja = "😌 この対戦は負けても減点なし", th = "😌 แพ้ตานี้ก็ไม่เสียแต้ม", vi = "😌 Thua trận này cũng không bị trừ điểm", id = "😌 Kalah di laga ini pun poin tidak berkurang", tw = "😌 這局輸了也不扣分"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ui.gold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    tr("🔁 그동안에도 사람 상대를 찾아요. 찾으면 이 판은 점수 없이 끝나고 바로 넘어가요",
                        "🔁 Still searching meanwhile. If someone shows up, this game ends with no score change and you jump in",
                        zh = "🔁 期间仍在寻找真人。找到后本局不计分结束并立即切换", hi = "🔁 इस बीच भी खोज जारी है। कोई मिला तो यह गेम बिना अंकों के खत्म होकर सीधे वहाँ चले जाएँगे",
                        es = "🔁 Seguimos buscando. Si aparece alguien, esta partida termina sin puntos y entras", fr = "🔁 On continue de chercher. Si quelqu’un arrive, cette partie s’arrête sans points et tu le rejoins",
                        ar = "🔁 نواصل البحث. إذا ظهر أحد تنتهي هذه المباراة بلا نقاط وتنتقل إليه", de = "🔁 Wir suchen weiter. Kommt jemand, endet diese Partie ohne Punkte und du wechselst",
                        pt = "🔁 Seguimos procurando. Se alguém aparecer, esta partida termina sem pontos e você entra", ru = "🔁 Поиск продолжается. Если кто-то найдётся, эта игра закончится без очков и вы перейдёте к нему",
                        ja = "🔁 その間も人をさがします。見つかったらこの対戦は点数なしで終わり、すぐ移ります", th = "🔁 ระหว่างนี้ยังหาคนอยู่ ถ้าเจอ เกมนี้จะจบแบบไม่นับแต้มแล้วย้ายไปทันที",
                        vi = "🔁 Vẫn đang tìm. Nếu có người, trận này kết thúc không tính điểm và bạn vào ngay", id = "🔁 Tetap mencari. Jika ada orang, laga ini selesai tanpa poin dan kamu langsung pindah", tw = "🔁 期間仍在尋找真人。找到後本局不計分結束並立即切換"),
                    fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("⏱ 사람 찾기가 끝나면 (10분이 지나거나 멈추면) 다음 판부터는 감점돼요", "⏱ Once the search ends (after 10 min or if you stop it), losses cost points again from the next game", zh = "⏱ 寻找结束后（10 分钟到了或手动停止），从下一局起输了会扣分", hi = "⏱ खोज खत्म होने पर (10 मिनट बाद या रोकने पर) अगले गेम से हार पर अंक कटेंगे", es = "⏱ Cuando termine la búsqueda (a los 10 min o si la detienes), desde la siguiente partida perder resta puntos", fr = "⏱ Une fois la recherche terminée (après 10 min ou si tu l’arrêtes), perdre coûte des points dès la partie suivante", ar = "⏱ عند انتهاء البحث (بعد 10 دقائق أو إذا أوقفته) ستُخصم النقاط عند الخسارة بدءًا من المباراة التالية", de = "⏱ Endet die Suche (nach 10 Min. oder wenn du sie stoppst), kosten Niederlagen ab der nächsten Partie wieder Punkte", pt = "⏱ Quando a busca terminar (após 10 min ou se você parar), perder tira pontos a partir da próxima partida", ru = "⏱ Когда поиск закончится (через 10 мин или если остановить), со следующей игры за поражение снова снимаются очки", ja = "⏱ さがすのが終わったら（10分たつか止めたら）、次の対戦から負けると減点されます", th = "⏱ เมื่อเลิกหา (ครบ 10 นาทีหรือกดหยุด) ตั้งแต่เกมถัดไปแพ้จะเสียแต้ม", vi = "⏱ Khi ngừng tìm (sau 10 phút hoặc khi bạn dừng), từ trận sau thua sẽ bị trừ điểm", id = "⏱ Setelah pencarian selesai (10 menit atau kamu hentikan), mulai laga berikutnya kalah akan mengurangi poin", tw = "⏱ 尋找結束後（10 分鐘到了或手動停止），從下一局起輸了會扣分"),
                    fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                VsCard(g.mySide, g.mySkin, g.myName, g.myCountry, g.myScore, isAi = false, Modifier.weight(1f), land = g.myLand)
                Text("VS", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Ui.gold, modifier = Modifier.padding(horizontal = 10.dp))
                VsCard(g.mySide.opponent, g.opponentSkin, g.opponentName, g.opponentCountry, g.opponentScore, isAi = g.aiLevel != null, Modifier.weight(1f), land = g.opponentLand)
            }
            // 👑 레드카펫이 카드 아래로 이어지는 자리
            if (g.mySkin == Animal.CROWN || g.opponentSkin == Animal.CROWN) Spacer(Modifier.height(36.dp))
            // 🚩 독립 햄스터 입장
            if (g.opponentLand || g.myLand) {
                Spacer(Modifier.height(16.dp))
                LandVsNotice(
                    when {
                        g.opponentLand && g.myLand -> tr("🚩 독립 햄스터끼리의 대결!", "🚩 Free Hamster vs Free Hamster!", zh = "🚩 独立仓鼠之间的对决！", es = "🚩 ¡Hámster libre contra hámster libre!",
                            fr = "🚩 Hamster libre contre hamster libre !", de = "🚩 Freier Hamster gegen freien Hamster!", pt = "🚩 Hamster livre contra hamster livre!", ru = "🚩 Свободный хомяк против свободного!", ja = "🚩 独立ハムスターどうしの対決！", th = "🚩 แฮมสเตอร์อิสระ vs แฮมสเตอร์อิสระ!", vi = "🚩 Hamster Độc lập vs Hamster Độc lập!", id = "🚩 Hamster Merdeka vs Hamster Merdeka!", hi = "🚩 आज़ाद हैम्स्टर बनाम आज़ाद हैम्स्टर!", ar = "🚩 هامستر حر ضد هامستر حر!", tw = "🚩 獨立倉鼠之間的對決！")
                        g.opponentLand -> tr("🚩 독립 햄스터와 만났어요!", "🚩 You've met a Free Hamster!", zh = "🚩 遇到了独立仓鼠！", es = "🚩 ¡Te enfrentas a un hámster libre!",
                            fr = "🚩 Tu affrontes un hamster libre !", de = "🚩 Du triffst einen freien Hamster!", pt = "🚩 Você encontrou um hamster livre!", ru = "🚩 Вам попался свободный хомяк!", ja = "🚩 独立ハムスターに出会った！", th = "🚩 คุณเจอแฮมสเตอร์อิสระ!", vi = "🚩 Bạn gặp một Hamster Độc lập!", id = "🚩 Kamu bertemu Hamster Merdeka!", hi = "🚩 आपका सामना एक आज़ाद हैम्स्टर से है!", ar = "🚩 قابلت هامستر حرًّا!", tw = "🚩 遇到了獨立倉鼠！")
                        else -> tr("🚩 독립 햄스터 입장!", "🚩 A Free Hamster enters!", zh = "🚩 独立仓鼠入场！", es = "🚩 ¡Entra un hámster libre!",
                            fr = "🚩 Un hamster libre entre en scène !", de = "🚩 Ein freier Hamster betritt die Arena!", pt = "🚩 Um hamster livre entrou!", ru = "🚩 Выходит свободный хомяк!", ja = "🚩 独立ハムスター入場！", th = "🚩 แฮมสเตอร์อิสระมาแล้ว!", vi = "🚩 Hamster Độc lập ra sân!", id = "🚩 Hamster Merdeka masuk!", hi = "🚩 एक आज़ाद हैम्स्टर आया!", ar = "🚩 دخل هامستر حر!", tw = "🚩 獨立倉鼠入場！")
                    },
                )
            }
            // 동물(시간 줄이기)을 썼으면 크게 알려줌: 갑자기 시간이 줄어 당황하지 않게
            g.opponentClock?.let { a ->
                Spacer(Modifier.height(16.dp))
                VsNotice(
                    tr("⏱ 상대가 ${a.label}을(를) 썼어요! 내 턴이 ${a.opponentTurnSec}초로 줄어요", "⏱ Your rival used a ${a.label}! Your turn is ${a.opponentTurnSec}s",
                        zh = "⏱ 对手用了${a.label}！你的回合缩短为 ${a.opponentTurnSec} 秒", es = "⏱ ¡Tu rival usó ${a.label}! Tu turno dura ${a.opponentTurnSec} s",
                        fr = "⏱ Ton adversaire a utilisé ${a.label} ! Ton tour dure ${a.opponentTurnSec} s", de = "⏱ Dein Gegner nutzt ${a.label}! Dein Zug: ${a.opponentTurnSec} s",
                        pt = "⏱ Seu rival usou ${a.label}! Seu turno tem ${a.opponentTurnSec} s", ru = "⏱ Соперник использовал: ${a.label}! Ваш ход — ${a.opponentTurnSec} с",
                        ja = "⏱ 相手が${a.label}を使った！自分のターンは${a.opponentTurnSec}秒", th = "⏱ คู่แข่งใช้ ${a.label}! ตาของคุณเหลือ ${a.opponentTurnSec} วิ", vi = "⏱ Đối thủ dùng ${a.label}! Lượt của bạn còn ${a.opponentTurnSec}s", id = "⏱ Lawan memakai ${a.label}! Giliranmu ${a.opponentTurnSec} dtk", hi = "⏱ विरोधी ने ${a.label} इस्तेमाल किया! आपकी बारी ${a.opponentTurnSec} सेकंड", ar = "⏱ استخدم خصمك ${a.label}! دورك ${a.opponentTurnSec} ث", tw = "⏱ 對手用了${a.label}！你的回合縮短為 ${a.opponentTurnSec} 秒"),
                    Ui.danger,
                )
            }
            g.myClock?.let { a ->
                Spacer(Modifier.height(10.dp))
                VsNotice(
                    tr("✨ 내 ${a.label} 효과! 상대 턴 ${a.opponentTurnSec}초", "✨ Your ${a.label}: rival's turn is ${a.opponentTurnSec}s",
                        zh = "✨ 我的${a.label}效果！对手回合 ${a.opponentTurnSec} 秒", es = "✨ Tu ${a.label}: el turno rival dura ${a.opponentTurnSec} s",
                        fr = "✨ Ton ${a.label} : tour adverse ${a.opponentTurnSec} s", de = "✨ Dein ${a.label}: Gegnerzug ${a.opponentTurnSec} s",
                        pt = "✨ Seu ${a.label}: turno do rival ${a.opponentTurnSec} s", ru = "✨ Ваш ${a.label}: ход соперника ${a.opponentTurnSec} с",
                        ja = "✨ 自分の${a.label}効果！相手のターン${a.opponentTurnSec}秒", th = "✨ ${a.label} ของคุณ: ตาของคู่แข่งเหลือ ${a.opponentTurnSec} วิ", vi = "✨ ${a.label} của bạn: lượt đối thủ còn ${a.opponentTurnSec}s", id = "✨ ${a.label} milikmu: giliran lawan ${a.opponentTurnSec} dtk", hi = "✨ आपका ${a.label}: विरोधी की बारी ${a.opponentTurnSec} सेकंड", ar = "✨ ${a.label} الخاص بك: دور الخصم ${a.opponentTurnSec} ث", tw = "✨ 我的${a.label}效果！對手回合 ${a.opponentTurnSec} 秒"),
                    Ui.accent,
                )
            }
            // 🎭 변신 햄스터: 이번 판에 무엇으로 변신했는지
            if (g.myMorph) {
                Spacer(Modifier.height(10.dp))
                VsNotice(
                    tr("🎭 첫 수를 두면 펑! 무엇으로 변신할까?", "🎭 Make your first move and — poof! What will you become?",
                        zh = "🎭 走完第一步就砰！会变成什么？", es = "🎭 Haz tu primera jugada y ¡puf! ¿En qué te convertirás?", fr = "🎭 Joue ton premier coup et pouf ! Que vas-tu devenir ?",
                        de = "🎭 Mach deinen ersten Zug – puff! Was wirst du?", pt = "🎭 Faça a primeira jogada e puf! No que vai virar?", ru = "🎭 Сделайте первый ход — пуф! В кого превратитесь?", ja = "🎭 最初の一手でポン！何にへんしんする？", th = "🎭 เดินตาแรกแล้ว — ปุ๊บ! จะกลายเป็นอะไรนะ?", vi = "🎭 Đi nước đầu tiên và — bùm! Bạn sẽ biến thành gì?", id = "🎭 Jalan pertama dan — puf! Kamu akan jadi apa?", hi = "🎭 पहली चाल चलें और — पूफ़! आप क्या बनेंगे?", ar = "🎭 قم بأول حركة و— بوف! ماذا ستصبح؟", tw = "🎭 走完第一步就砰！會變成什麼？"),
                    Color(0xFF6E8B4E),
                )
            }
            if (g.opponentMorph) {
                Spacer(Modifier.height(10.dp))
                VsNotice(
                    tr("🎭 상대도 변신 햄스터! 무엇으로 변할까?", "🎭 Your rival is a Morph Hamster! What will it become after its first move?",
                        zh = "🎭 对手是变身仓鼠！变成了什么？", es = "🎭 ¡Tu rival es un hámster cambiaformas!", fr = "🎭 L’adversaire est un hamster métamorphe !",
                        de = "🎭 Dein Gegner ist ein Verwandlungshamster!", pt = "🎭 O rival é um hamster transformista!", ru = "🎭 Соперник — хомяк-оборотень!", ja = "🎭 相手はへんしんハムスター！何になった？", th = "🎭 คู่แข่งเป็นแฮมสเตอร์แปลงร่าง! เดินตาแรกแล้วจะกลายเป็นอะไร?", vi = "🎭 Đối thủ là Hamster biến hình! Sau nước đầu sẽ thành gì?", id = "🎭 Lawan adalah Hamster Berubah! Jadi apa setelah jalan pertama?", hi = "🎭 विरोधी रूप बदलू हैम्स्टर है! पहली चाल के बाद क्या बनेगा?", ar = "🎭 خصمك هامستر متحوّل! ماذا سيصبح بعد أول حركة؟", tw = "🎭 對手是變身倉鼠！變成了什麼？"),
                    Color(0xFF6E8B4E),
                )
            }
            // 🛡️ 기사 햄스터: 오늘 방패가 남았는지
            if (Animal.KNIGHT in g.myFx && g.online && g.aiLevel == null && (!g.friend || g.friendRated)) {
                if (g.shieldReady) {
                    Spacer(Modifier.height(10.dp))
                    VsNotice(
                        tr("🛡️ 기사의 방패: 오늘 첫 패배는 점수가 안 깎여요", "🛡️ Knight's shield: today's first loss costs no points",
                            zh = "🛡️ 骑士之盾：今天第一次输不扣分", es = "🛡️ Escudo: tu primera derrota de hoy no resta puntos", fr = "🛡️ Bouclier : ta 1re défaite du jour ne coûte rien",
                            de = "🛡️ Ritterschild: erste Niederlage heute kostet nichts", pt = "🛡️ Escudo: a 1ª derrota de hoje não tira pontos", ru = "🛡️ Щит: первое поражение сегодня без потерь", ja = "🛡️ 騎士の盾：今日最初の負けは点数が減らない", th = "🛡️ โล่อัศวิน: แพ้ครั้งแรกของวันนี้ไม่เสียแต้ม", vi = "🛡️ Khiên hiệp sĩ: thua lần đầu hôm nay không mất điểm", id = "🛡️ Perisai ksatria: kalah pertama hari ini tanpa kehilangan poin", hi = "🛡️ नाइट की ढाल: आज की पहली हार पर अंक नहीं कटेंगे", ar = "🛡️ درع الفارس: أول خسارة اليوم بلا خسارة نقاط", tw = "🛡️ 騎士之盾：今天第一次輸不扣分"),
                        Color(0xFF6F8FD8),
                    )
                }
            }
            // 👑 왕관 햄스터 입장
            if (g.mySkin == Animal.CROWN || g.opponentSkin == Animal.CROWN) {
                Spacer(Modifier.height(10.dp))
                VsNotice(if (g.mySkin == Animal.CROWN) PremiumText.crownEnterMine else PremiumText.crownEnterRival, Color(0xFFC62828))
            }
            // 🦄 유니콘 등장 / 내 무지개 축복
            if (g.opponentSkin == Animal.UNICORN) {
                Spacer(Modifier.height(10.dp))
                VsNotice(
                    tr("🦄 다이아 전용 유니콘 햄스터 등장!", "🦄 A Diamond-only Unicorn Hamster appears!", zh = "🦄 钻石专属独角兽登场！", es = "🦄 ¡Aparece un unicornio exclusivo de Diamante!",
                        fr = "🦄 Une licorne réservée au Diamant apparaît !", de = "🦄 Ein Diamant-Einhorn erscheint!", pt = "🦄 Surge um unicórnio exclusivo do Diamante!",
                        ru = "🦄 Появился единорог для Алмазов!", ja = "🦄 ダイヤ専用ユニコーン登場！", th = "🦄 แฮมสเตอร์ยูนิคอร์นเฉพาะระดับเพชรปรากฏ!", vi = "🦄 Hamster Kỳ lân chỉ dành cho Kim cương xuất hiện!", id = "🦄 Hamster Unicorn khusus Berlian muncul!", hi = "🦄 सिर्फ़ डायमंड वाला यूनिकॉर्न हैम्स्टर आया!", ar = "🦄 ظهر هامستر وحيد القرن الخاص بالماس!", tw = "🦄 鑽石專屬獨角獸登場！"),
                    Color(0xFF8E6CF0),
                )
            }
            if (g.mySkin == Animal.UNICORN) {
                Spacer(Modifier.height(10.dp))
                VsNotice(
                    tr("🌈 무지개 축복: 이기면 💰+${Shop.UNICORN_WIN_COINS}", "🌈 Rainbow blessing: win = 💰+${Shop.UNICORN_WIN_COINS}", zh = "🌈 彩虹祝福：赢了 💰+${Shop.UNICORN_WIN_COINS}",
                        es = "🌈 Bendición arcoíris: gana = 💰+${Shop.UNICORN_WIN_COINS}", fr = "🌈 Bénédiction : victoire = 💰+${Shop.UNICORN_WIN_COINS}", de = "🌈 Regenbogensegen: Sieg = 💰+${Shop.UNICORN_WIN_COINS}",
                        pt = "🌈 Bênção arco-íris: vitória = 💰+${Shop.UNICORN_WIN_COINS}", ru = "🌈 Благословение: победа = 💰+${Shop.UNICORN_WIN_COINS}", ja = "🌈 にじの祝福：勝つと 💰+${Shop.UNICORN_WIN_COINS}", th = "🌈 พรสายรุ้ง: ชนะ = 💰+${Shop.UNICORN_WIN_COINS}", vi = "🌈 Phước lành cầu vồng: thắng = 💰+${Shop.UNICORN_WIN_COINS}", id = "🌈 Berkah pelangi: menang = 💰+${Shop.UNICORN_WIN_COINS}", hi = "🌈 इंद्रधनुषी आशीर्वाद: जीत = 💰+${Shop.UNICORN_WIN_COINS}", ar = "🌈 بركة قوس قزح: الفوز = 💰+${Shop.UNICORN_WIN_COINS}", tw = "🌈 彩虹祝福：贏了 💰+${Shop.UNICORN_WIN_COINS}"),
                    Color(0xFFFF7EB3),
                )
            }
            // 🐰 연승 토끼 5연승 이상이면 알림
            if (g.opponentSkin == Animal.RABBIT && g.opponentRibbons >= Shop.RABBIT_MAX_RIBBONS) {
                Spacer(Modifier.height(10.dp))
                VsNotice(
                    tr("🔥 상대가 연승 햄스터로 5연승 이상 중!", "🔥 Your rival's Streak Hamster is on a 5+ win streak!",
                        zh = "🔥 对手的连胜仓鼠已经 5 连胜以上！", hi = "🔥 विरोधी का जीत हैम्स्टर लगातार 5+ जीत पर है!", es = "🔥 ¡El Hámster racha de tu rival lleva 5+ victorias seguidas!", fr = "🔥 Le Hamster série adverse est sur 5+ victoires d’affilée !", ar = "🔥 هامستر الانتصارات لدى خصمك في سلسلة 5+ انتصارات!", de = "🔥 Der Siegeshamster deines Gegners hat 5+ Siege in Folge!", pt = "🔥 O Hamster da sequência do rival está com 5+ vitórias seguidas!", ru = "🔥 Хомяк-серия соперника — серия 5+ побед!", ja = "🔥 相手のれんしょうハムスターが5連勝以上中！", th = "🔥 แฮมสเตอร์ชนะรวดของคู่แข่งชนะติดกัน 5+ ครั้ง!", vi = "🔥 Hamster chuỗi thắng của đối thủ đang thắng 5+ trận liền!", id = "🔥 Hamster Beruntun lawan sedang 5+ menang beruntun!", tw = "🔥 對手的連勝倉鼠已經 5 連勝以上！"),
                    Color(0xFFFF8A3D),
                )
            }
            if (g.mySkin == Animal.RABBIT && g.myRibbons > 0) {
                Spacer(Modifier.height(10.dp))
                val n = g.myRibbons
                VsNotice(
                    if (n >= Shop.RABBIT_MAX_RIBBONS) {
                        tr("🔥 내 연승 햄스터 5연승 이상! 이기면 💰+${Shop.RABBIT_MORE_COINS}", "🔥 Your Streak Hamster is on 5+ wins! Win = 💰+${Shop.RABBIT_MORE_COINS}",
                            zh = "🔥 我的连胜仓鼠 5 连胜以上！赢了 💰+${Shop.RABBIT_MORE_COINS}", hi = "🔥 आपका जीत हैम्स्टर लगातार 5+ जीत पर है! जीत = 💰+${Shop.RABBIT_MORE_COINS}", es = "🔥 ¡Tu Hámster racha lleva 5+! Gana = 💰+${Shop.RABBIT_MORE_COINS}", fr = "🔥 Ton Hamster série est à 5+ ! Victoire = 💰+${Shop.RABBIT_MORE_COINS}", ar = "🔥 هامستر الانتصارات لديك في 5+ انتصارات! الفوز = 💰+${Shop.RABBIT_MORE_COINS}", de = "🔥 Dein Siegeshamster hat 5+ Siege! Sieg = 💰+${Shop.RABBIT_MORE_COINS}", pt = "🔥 Seu Hamster da sequência está com 5+! Vitória = 💰+${Shop.RABBIT_MORE_COINS}", ru = "🔥 Ваш Хомяк-серия: 5+ побед! Победа = 💰+${Shop.RABBIT_MORE_COINS}", ja = "🔥 自分のれんしょうハムスターが5連勝以上！勝つと 💰+${Shop.RABBIT_MORE_COINS}", th = "🔥 แฮมสเตอร์ชนะรวดของคุณชนะ 5+ ครั้งแล้ว! ชนะ = 💰+${Shop.RABBIT_MORE_COINS}", vi = "🔥 Hamster chuỗi thắng của bạn đã thắng 5+ trận! Thắng = 💰+${Shop.RABBIT_MORE_COINS}", id = "🔥 Hamster Beruntun-mu sudah 5+ menang! Menang = 💰+${Shop.RABBIT_MORE_COINS}", tw = "🔥 我的連勝倉鼠 5 連勝以上！贏了 💰+${Shop.RABBIT_MORE_COINS}")
                    } else {
                        val next = if (n < 2) 3 else 5
                        val coins = if (next == 3) Shop.RABBIT_3_COINS else Shop.RABBIT_5_COINS
                        tr("🐰 지금 ${n}연승 · ${next}연승이면 💰+$coins", "🐰 $n in a row · $next wins = 💰+$coins",
                            zh = "🐰 当前${n}连胜 · ${next}连胜 💰+$coins", es = "🐰 $n seguidas · $next = 💰+$coins", fr = "🐰 $n d’affilée · $next = 💰+$coins",
                            de = "🐰 $n in Folge · $next = 💰+$coins", pt = "🐰 $n seguidas · $next = 💰+$coins", ru = "🐰 $n подряд · $next = 💰+$coins", ja = "🐰 今${n}連勝 · ${next}連勝で 💰+$coins", th = "🐰 ชนะรวด ${n} · ชนะ ${next} = 💰+${coins}", vi = "🐰 ${n} liên tiếp · ${next} trận = 💰+${coins}", id = "🐰 ${n} beruntun · ${next} menang = 💰+${coins}", hi = "🐰 लगातार ${n} · ${next} जीत = 💰+${coins}", ar = "🐰 ${n} على التوالي · ${next} انتصارات = 💰+${coins}", tw = "🐰 當前${n}連勝 · ${next}連勝 💰+${coins}")
                    },
                    Color(0xFFFF7EB3),
                )
            }
        }
    }
}

/** 🐰 연승 리본 배지: 🎀n (5연승 이상은 금빛 🎀5+), [exact]면 "🎀 n연승" */
@Composable
private fun RibbonBadge(n: Int, exact: Boolean = false) {
    if (n <= 0) return
    val gold = n >= Shop.RABBIT_MAX_RIBBONS
    Spacer(Modifier.width(6.dp))
    Text(
        when {
            exact -> tr("🎀 ${n}연승", "🎀 $n in a row", zh = "🎀 ${n}连胜", es = "🎀 $n seguidas", fr = "🎀 $n d’affilée", de = "🎀 $n in Folge", pt = "🎀 $n seguidas", ru = "🎀 $n подряд", ja = "🎀 ${n}連勝", th = "🎀 ชนะรวด ${n}", vi = "🎀 ${n} liên tiếp", id = "🎀 ${n} beruntun", hi = "🎀 लगातार ${n}", ar = "🎀 ${n} على التوالي", tw = "🎀 ${n}連勝")
            gold -> "🎀${Shop.RABBIT_MAX_RIBBONS}+"
            else -> "🎀$n"
        },
        fontWeight = FontWeight.Black, fontSize = 14.sp, color = if (gold) Color(0xFF6B4A00) else Color.White,
        modifier = Modifier
            .background(
                if (gold) Brush.horizontalGradient(listOf(Color(0xFFFFE27A), Color(0xFFFFB300)))
                else Brush.horizontalGradient(listOf(Color(0xFFFF7EB3), Color(0xFFFF5C8A))),
                RoundedCornerShape(50),
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun VsNotice(text: String, color: Color) {
    Text(
        text, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center,
        modifier = Modifier.background(color, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

/** 🚩 독립 햄스터 안내: 무지개 띠가 흘러가는 배지 */
@Composable
private fun LandVsNotice(text: String) {
    val t = rememberInfiniteTransition(label = "landVs")
    val shift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2_000, easing = androidx.compose.animation.core.LinearEasing)), label = "shift")
    val rainbow = listOf(Color(0xFFFF7FAE), Color(0xFFFFB86B), Color(0xFFF5C400), Color(0xFF6CCB8F), Color(0xFF6EA8FF), Color(0xFFB58CFF), Color(0xFFFF7FAE))
    Text(
        text, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center,
        style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color(0x66000000), androidx.compose.ui.geometry.Offset(0f, 2f), 4f)),
        modifier = Modifier
            .background(Brush.horizontalGradient(rainbow, startX = -600f * shift, endX = 600f - 600f * shift, tileMode = androidx.compose.ui.graphics.TileMode.Repeated), RoundedCornerShape(16.dp))
            .border(2.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

@Composable
private fun VsCard(side: Side, skin: Animal?, name: String, country: String?, score: Int?, isAi: Boolean, modifier: Modifier, land: Boolean = false) {
    // 🚩 독립 햄스터: 무지개 테두리가 돌고, 깃발이 위에서 쿵 꽂힘
    val t = rememberInfiniteTransition(label = "vsLand")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(3_000, easing = androidx.compose.animation.core.LinearEasing)), label = "spin")
    val drop = remember { Animatable(if (land) -120f else 0f) }
    LaunchedEffect(land) {
        if (!land) return@LaunchedEffect
        delay(350)
        drop.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 300f))
    }
    LaunchedEffect(land) {
        if (land) { delay(450); com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.RANK_UP) }
    }
    val rainbow = listOf(Color(0xFFFF7FAE), Color(0xFFFFB86B), Color(0xFFFFE066), Color(0xFF8EDB9F), Color(0xFF7FB8FF), Color(0xFFB58CFF), Color(0xFFFF7FAE))
    // 👑 왕관 햄스터 입장: 레드카펫이 촤르륵 펼쳐지고 왕관이 쿵, 팡파레
    val royal = skin == Animal.CROWN
    val carpet = remember { Animatable(0f) }
    val crownDrop = remember { Animatable(if (royal) -140f else 0f) }
    LaunchedEffect(royal) {
        if (!royal) return@LaunchedEffect
        delay(200)
        com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.RANK_UP)
        carpet.animateTo(1f, tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        crownDrop.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 320f))
    }
    Box(
        modifier.fillMaxHeight().then(
            if (royal) Modifier.drawBehind { drawRedCarpet(carpet.value, spin) } else Modifier,
        ),
    ) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = if (land) Color(0xFFFFFBEF) else Color.White),
        modifier = Modifier
            .fillMaxHeight()
            .then(
                // 무지개 테두리: 카드 뒤에서 무지개가 빙글 돌고, 4dp만 보임
                if (land) Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .drawBehind {
                        rotate(spin) {
                            val d = size.maxDimension * 1.5f
                            drawCircle(Brush.sweepGradient(rainbow, center), d, center)
                        }
                    }
                    .padding(4.dp)
                else Modifier,
            ),
    ) {
        Column(
            Modifier.fillMaxSize().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Critter(side, Modifier.size(72.dp), skin = skin, happy = true)
            Text(if (isAi) "🤖" else Country.flag(country), fontSize = 30.sp)
            if (!isAi && country != null) {
                Text(Country.name(country), fontSize = 12.sp, color = Ui.text.copy(alpha = 0.7f), textAlign = TextAlign.Center, maxLines = 1)
            }
            Text(
                name, fontWeight = FontWeight.Black, fontSize = 15.sp, color = Ui.text,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            if (!isAi && score != null && score > 0) RankBadge(score)
            if (land) {
                Spacer(Modifier.height(6.dp))
                IndependentBadge()
            }
        }
    }
        if (land) WavingFlag(Modifier.size(54.dp).align(Alignment.TopEnd).offset(x = 8.dp, y = (-22).dp + drop.value.dp))
        if (royal && carpet.value > 0.95f) Text("👑", fontSize = 34.sp, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-26).dp + crownDrop.value.dp))
    }
}

/** 👑 레드카펫: 카드 아래에서 금테 두른 빨간 카펫이 [p](0~1)만큼 펼쳐지고, 금가루가 반짝 ([sec]은 반짝임 시계, 각도) */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRedCarpet(p: Float, sec: Float) {
    if (p <= 0f) return
    // 카드 뒤 위쪽부터 카드보다 넓게 깔려서 양옆 금테가 보이고, 카드 아래로 길게 이어짐
    val top = size.height * 0.12f
    val full = size.height * 1.3f
    val len = full * p
    val wTop = size.width * 1.1f
    val wBot = size.width * 1.45f
    val cx = size.width / 2f
    val widthAt = { y: Float -> wTop + (wBot - wTop) * ((y - top) / full) }
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx - wTop / 2f, top)
        lineTo(cx + wTop / 2f, top)
        lineTo(cx + widthAt(top + len) / 2f, top + len)
        lineTo(cx - widthAt(top + len) / 2f, top + len)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(Color(0xFFB71C1C), Color(0xFFE53935)), top, top + len))
    drawPath(path, Color(0xFFFFC94D), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx()))
    // 금가루
    for (i in 0 until 10) {
        val fx = ((i * 37) % 100) / 100f - 0.5f
        val fy = ((i * 53) % 100) / 100f
        val y = top + len * fy
        val x = cx + widthAt(y) * fx * 0.9f
        val a = 0.5f + 0.5f * kotlin.math.sin(Math.toRadians((sec * 2f + i * 36f).toDouble())).toFloat()
        drawCircle(Color(0xFFFFE680).copy(alpha = a), 2.5.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y))
    }
}

/**
 * 남은 턴 시간: 큰 숫자 + 줄어드는 게이지.
 * 초록 → 주황 → 빨강으로 바뀌고, 마지막 5초는 깜빡입니다.
 */
@Composable
private fun TurnTimer(g: GameUi, now: Long) {
    val deadline = g.turnDeadline
    val total = (g.turnSec ?: 0) * 1000L
    if (g.finished || deadline == null || total <= 0) return
    val leftMs = (deadline - now).coerceIn(0, total)
    val leftSec = ((leftMs + 999) / 1000).toInt()
    val fraction = leftMs.toFloat() / total
    val urgent = leftMs <= 5_000
    val color = when {
        urgent -> Ui.danger
        fraction > 0.5f -> Color(0xFF43A047)
        else -> Color(0xFFFF9800)
    }
    val t = rememberInfiniteTransition(label = "timer")
    val blink by t.animateFloat(1f, 0.25f, infiniteRepeatable(tween(250), RepeatMode.Reverse), label = "blink")
    val alpha = if (urgent) blink else 1f
    val mine = g.turn == g.mySide
    // ⏱ 내 시간 5초 남으면 1초마다 째깍
    LaunchedEffect(leftSec, mine) {
        if (mine && leftSec in 1..5) com.bubble.game.audio.Music.sfx(com.bubble.game.audio.Music.Sfx.TICK)
    }
    // ❄️ 눈송이 · ✨ 황금 햄스터: 내 시간일 때 게이지 테마 (모습만, 시간은 그대로)
    val theme = if (mine) timerTheme(g.mySkin) else null
    val drift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2_400, easing = androidx.compose.animation.core.LinearEasing)), label = "drift")
    // 🥷 닌자냥 연막: 상대가 닌자냥이면 상대 시간이 연기에 가려짐 (마지막 5초는 걷힘)
    val smoke = !mine && Animal.NINJA_CAT in g.opponentFx && leftMs > Shop.NINJA_REVEAL_SEC * 1000L

    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (mine) tr("내 시간", "Your time", zh = "我的时间", hi = "आपका समय", es = "Tu tiempo", fr = "Ton temps",
                    ar = "وقتك", de = "Deine Zeit", pt = "Seu tempo", ru = "Ваше время", ja = "自分の時間", th = "เวลาของฉัน", vi = "Giờ của tôi", id = "Waktuku", tw = "我的時間")
                else tr("상대 시간", "Their time", zh = "对手时间", hi = "विरोधी का समय", es = "Tiempo rival", fr = "Temps adverse",
                    ar = "وقت الخصم", de = "Gegnerzeit", pt = "Tempo do rival", ru = "Время соперника", ja = "相手の時間", th = "เวลาคู่แข่ง", vi = "Giờ đối thủ", id = "Waktu lawan", tw = "對手時間"),
                fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.7f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (smoke) "🌫️ ?" else "${theme?.icon ?: "⏱"} $leftSec",
                fontSize = if (urgent) 40.sp else 32.sp,
                fontWeight = FontWeight.Black,
                color = if (theme != null && !urgent) theme.colors[2] else color,
                modifier = Modifier.alpha(alpha),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.7f)),
        ) {
            if (smoke) {
                // 🌫️ 연기가 게이지를 덮고 천천히 흘러감
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    drawRect(Color(0xFF9AA0AA))
                    for (i in 0 until 6) {
                        val x = size.width * (((i / 6f) + drift) % 1f)
                        drawCircle(Color(0xFFD9DCE2).copy(alpha = 0.8f), size.height * 0.9f, androidx.compose.ui.geometry.Offset(x, size.height * (0.3f + 0.4f * (i % 2))))
                    }
                }
            } else Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .alpha(alpha)
                    .then(
                        if (theme != null && !urgent) Modifier.background(Brush.horizontalGradient(theme.colors), RoundedCornerShape(50))
                        else Modifier.background(color, RoundedCornerShape(50)),
                    ),
            )
        }
        // 게이지 위로 눈송이 / 금화가 흩날림
        if (theme != null) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(26.dp).offset(y = (-19).dp)) {
                for (i in 0 until 7) {
                    val x = size.width * fraction * ((i + drift) / 7f)
                    val y = size.height * (0.5f + 0.4f * kotlin.math.sin((drift * 6.28f) + i * 1.7f))
                    fxShape(theme.flake, androidx.compose.ui.geometry.Offset(x, y), 4.dp.toPx() + (i % 3) * 1.dp.toPx(), theme.colors[1 + i % 2].copy(alpha = 0.9f), drift * 360f + i * 40f)
                }
            }
        }
    }
}

/** 부스터 그림: 반짝이는 ×3 */
@Composable
private fun BoostArt() {
    val t = rememberInfiniteTransition(label = "boost")
    val pulse by t.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "pulse")
    Box(contentAlignment = Alignment.Center) {
        Text(
            "×3",
            fontSize = 44.sp, fontWeight = FontWeight.Black,
            color = Ui.primaryDark,
            modifier = Modifier.scale(pulse),
        )
        Text("🚀", fontSize = 22.sp, modifier = Modifier.align(Alignment.TopEnd).offset(x = 14.dp, y = (-10).dp))
    }
}


/**
 * 🛠 관리자 창: 닉네임으로 찾아(빈 칸이면 나) 점수 · 💰 상점 포인트 · 💖 물약을 넣은 값으로 바꿈.
 * 서버가 관리자 이메일인지 다시 확인하고 기록(adminLogs)을 남김.
 */
@Composable
private fun AdminDialog(vm: AppViewModel, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<com.bubble.game.data.AdminUser>>(emptyList()) }
    var picked by remember { mutableStateOf<com.bubble.game.data.AdminUser?>(null) }
    var score by remember { mutableStateOf("") }
    var coins by remember { mutableStateOf("") }
    var potions by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }
    var showReports by remember { mutableStateOf(false) }
    var showSales by remember { mutableStateOf(false) }
    var confirmBan by remember { mutableStateOf<com.bubble.game.data.AdminUser?>(null) }
    if (showReports) AdminReportsDialog(vm, onClose = { showReports = false })
    if (showSales) AdminSalesDialog(vm, onClose = { showSales = false })
    confirmBan?.let { u ->
        AlertDialog(
            onDismissRequest = { confirmBan = null },
            title = { Text(if (u.banned) "✅ ${u.name} 정지 풀기?" else "⛔ ${u.name} 이용 정지?", fontWeight = FontWeight.Black) },
            text = { Text(if (u.banned) "다시 로그인하고 대전할 수 있어요." else "로그인과 대전이 바로 막히고, 같은 구글 계정으로 다시 가입도 못 해요. 이번 주 주간 랭킹에서도 빠져요. 나중에 풀 수 있어요.") },
            confirmButton = { TextButton(onClick = { vm.adminBan(u.uid, u.name, !u.banned) { vm.adminFind(u.uid) { l -> found = l; l.firstOrNull()?.let { picked = it } } }; confirmBan = null }) { Text(if (u.banned) "정지 풀기" else "정지", color = Ui.danger, fontWeight = FontWeight.Black) } },
            dismissButton = { TextButton(onClick = { confirmBan = null }) { Text("취소") } },
        )
    }
    fun pick(u: com.bubble.game.data.AdminUser) {
        picked = u; score = u.score.toString(); coins = u.coins.toString(); potions = u.potions.toString()
    }
    LaunchedEffect(Unit) { vm.adminFind("") { list -> found = list; list.firstOrNull()?.let(::pick) } }
    val num = { s: String -> s.filter { it.isDigit() }.take(8) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("🛠 관리자 · 포인트 수정", fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(query, { query = it.take(30) }, singleLine = true, modifier = Modifier.weight(1f),
                        label = { Text("닉네임 (빈 칸 = 나)") })
                    Spacer(Modifier.width(6.dp))
                    TextButton(onClick = { vm.adminFind(query) { list -> found = list; searched = true; list.firstOrNull()?.let(::pick) } }) { Text("찾기") }
                }
                // 🚩 신고 목록 (처리 안 된 것만)
                Button(onClick = { showReports = true }, modifier = Modifier.fillMaxWidth()) { Text("🚩 신고 목록") }
                // 📊 무엇이 얼마나 팔렸는지
                Button(onClick = { showSales = true }, modifier = Modifier.fillMaxWidth()) { Text("📊 판매 통계") }
                // 🔔 주간 랭킹 마감 알림을 지금 나에게만 보내 보기
                OutlinedButton(onClick = { vm.adminTestPush(); onClose() }, modifier = Modifier.fillMaxWidth()) {
                    Text("🔔 주간 랭킹 알림 테스트 (나에게)")
                }
                if (searched && found.isEmpty()) Text("찾는 사용자가 없어요", color = Ui.danger, fontSize = 13.sp)
                found.forEach { u ->
                    Text(
                        (if (picked?.uid == u.uid) "✅ " else "• ") + (if (u.banned) "⛔ " else "") + "${u.name} · ${u.score}점 · 💰${u.coins} · 💖${u.potions}",
                        fontSize = 13.sp, fontWeight = if (picked?.uid == u.uid) FontWeight.Black else FontWeight.Normal,
                        modifier = Modifier.fillMaxWidth().clickable { pick(u) }.padding(vertical = 4.dp),
                    )
                }
                picked?.let { u ->
                    Text("고칠 사람: ${u.name}", fontWeight = FontWeight.Bold, color = Ui.accent)
                    OutlinedTextField(score, { score = num(it) }, singleLine = true, label = { Text("점수 (랭킹·계급)") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    OutlinedTextField(coins, { coins = num(it) }, singleLine = true, label = { Text("💰 상점 포인트") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    OutlinedTextField(potions, { potions = num(it) }, singleLine = true, label = { Text("💖 부활물약") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    Text("넣은 값으로 바뀌어요 (0 ~ 1000만) · 기록이 남아요", fontSize = 11.sp, color = Ui.text.copy(alpha = 0.6f))
                    // ✏️ 닉네임 초기화 · ⛔ 이용 정지 (내 계정은 빼고)
                    if (u.uid != vm.lobby.value.profile?.uid) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { vm.adminResetName(u.uid, u.name) { vm.adminFind(u.uid) { l -> found = l; l.firstOrNull()?.let(::pick) } } }, modifier = Modifier.weight(1f)) {
                                Text("✏️ 닉네임 초기화", fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { confirmBan = u }, modifier = Modifier.weight(1f)) {
                                Text(if (u.banned) "✅ 정지 풀기" else "⛔ 이용 정지", fontSize = 12.sp, color = if (u.banned) Ui.accent else Ui.danger)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val u = picked
            TextButton(
                enabled = u != null && score.isNotEmpty() && coins.isNotEmpty() && potions.isNotEmpty(),
                onClick = { if (u != null) { vm.adminSet(u, score.toInt(), coins.toInt(), potions.toInt()); onClose() } },
            ) { Text("저장", fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("닫기") } },
    )
}


/** 📊 판매 통계에 보이는 상품 이름 (동물·스킨은 Animal 이름) */
private fun saleName(id: String): String = when (id) {
    "POTION" -> "💖 부활물약"
    "WRAP" -> "🫧 뽁뽁이"
    "BOOST" -> "🚀 부스터"
    "RENAME" -> "✏️ 닉네임 변경권"
    "LAND" -> "🚩 땅"
    "remove_ads" -> "🚫 광고 제거"
    else -> if (id.startsWith("points_")) "💰 ${id.removePrefix("points_")} 포인트" else com.bubble.game.game.Animal.of(id)?.label ?: id
}

private val SALES_PERIODS = listOf("today" to "오늘", "week" to "7일", "month" to "30일", "all" to "전체")
private val STORE_KO = mapOf("play" to "Google Play", "apple" to "App Store", "onestore" to "원스토어")

/**
 * 🛠 관리자 · 📊 판매 통계: 오늘 / 7일 / 30일 / 전체.
 * 상점 판매(💰·점수로 산 것)는 기록을 시작한 날부터, 현금 결제는 처음부터, "가진 사람"은 지금 가진 사람 수(땅·유료 스킨).
 */
@Composable
private fun AdminSalesDialog(vm: AppViewModel, onClose: () -> Unit) {
    var data by remember { mutableStateOf<com.bubble.game.data.AdminSales?>(null) }
    var period by remember { mutableStateOf("week") }
    val reload = { vm.adminSales { data = it } }
    LaunchedEffect(Unit) { reload() }
    val small = Ui.text.copy(alpha = 0.6f)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("📊 판매 통계", fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val d = data
                if (d == null) Text("불러오는 중…", fontSize = 13.sp)
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        SALES_PERIODS.forEach { (key, label) ->
                            val on = period == key
                            Text(
                                label, fontSize = 13.sp, fontWeight = if (on) FontWeight.Black else FontWeight.Normal,
                                color = if (on) Color.White else Ui.text,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                                    .background(if (on) Ui.accent else Ui.text.copy(alpha = 0.06f), RoundedCornerShape(50))
                                    .clickable { period = key }.padding(vertical = 6.dp),
                            )
                        }
                    }

                    // 🛒 상점 판매
                    Text("🛒 상점 판매 (💰·점수로 산 것)", fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 6.dp))
                    Text(d.since?.let { "기록 시작: $it (그 전 판매는 없어요)" } ?: "아직 기록이 없어요 (서버 배포 뒤부터 쌓여요)", fontSize = 11.sp, color = small)
                    val items = d.items[period].orEmpty().entries.sortedByDescending { it.value.orders }
                    if (items.isEmpty()) Text("판매 없음", fontSize = 13.sp, color = small)
                    items.forEach { (id, s) ->
                        Column {
                            Text("${saleName(id)} · ${s.qty}개 (${s.orders}건)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("💰 ${s.coins} · 점수 ${s.score}", fontSize = 11.sp, color = small)
                        }
                    }
                    if (items.isNotEmpty()) {
                        Text("합계 ${items.sumOf { it.value.orders }}건 · 💰 ${items.sumOf { it.value.coins }} · 점수 ${items.sumOf { it.value.score }}",
                            fontSize = 12.sp, color = Ui.accent, fontWeight = FontWeight.Bold)
                    }

                    // 💳 현금 결제
                    Text("💳 현금 결제", fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp))
                    val paid = d.paid[period].orEmpty().entries.sortedByDescending { it.value.n }
                    if (paid.isEmpty()) Text("결제 없음", fontSize = 13.sp, color = small)
                    paid.forEach { (id, p) ->
                        Text("${saleName(id)} · ${p.n}건" + (if (p.refunded > 0) " (환불 ${p.refunded})" else ""), fontSize = 13.sp)
                    }
                    if (d.stores.isNotEmpty()) {
                        Text("전체 기간 스토어별: " + d.stores.entries.sortedByDescending { it.value }.joinToString(" · ") { "${STORE_KO[it.key] ?: it.key} ${it.value}" },
                            fontSize = 11.sp, color = small)
                    }

                    // 👥 지금 가진 사람
                    Text("👥 지금 가진 사람 (한 번 사면 계속)", fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp))
                    Text("기록 전 판매까지 들어가요 · 탈퇴한 사람은 빠져요 · 기간과 상관없음", fontSize = 11.sp, color = small)
                    d.owners.entries.sortedByDescending { it.value }.forEach { (id, n) ->
                        Text("${saleName(id)} · ${n}명", fontSize = 13.sp)
                    }

                    // 📈 최근 14일 상점 판매 건수 (막대)
                    val days = d.days.take(14)
                    if (days.any { it.orders > 0 }) {
                        Text("📈 최근 14일 상점 판매", fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp))
                        val max = days.maxOf { it.orders }.coerceAtLeast(1L)
                        days.forEach { day ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(day.day.drop(5), fontSize = 11.sp, color = small, modifier = Modifier.width(44.dp))
                                Box(Modifier.weight(1f).height(10.dp)) {
                                    Box(Modifier.fillMaxWidth(day.orders.toFloat() / max).height(10.dp).background(Ui.accent.copy(alpha = 0.7f), RoundedCornerShape(4.dp)))
                                }
                                Text(" ${day.orders}", fontSize = 11.sp, modifier = Modifier.width(36.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { data = null; reload() }) { Text("새로고침") } },
        dismissButton = { TextButton(onClick = onClose) { Text("닫기") } },
    )
}

private val REPORT_REASON_KO = mapOf("name" to "닉네임", "cheat" to "부정행위", "abuse" to "비매너", "other" to "기타")

/**
 * 🛠 관리자 · 🚩 신고 목록: 처리 안 된 신고를 대상별로 (신고한 사람이 많은 순).
 * 문제없음 · 닉네임 초기화(Player####) · ⛔ 이용 정지. 처리하면 그 사람의 신고는 목록에서 빠져요.
 */
@Composable
private fun AdminReportsDialog(vm: AppViewModel, onClose: () -> Unit) {
    var list by remember { mutableStateOf<List<com.bubble.game.data.AdminReport>?>(null) }
    var confirmBan by remember { mutableStateOf<com.bubble.game.data.AdminReport?>(null) }
    val reload = { vm.adminReports { list = it } }
    LaunchedEffect(Unit) { reload() }
    confirmBan?.let { r ->
        AlertDialog(
            onDismissRequest = { confirmBan = null },
            title = { Text("⛔ ${r.name} 이용 정지?", fontWeight = FontWeight.Black) },
            text = { Text("로그인과 대전이 바로 막히고, 같은 구글 계정으로 다시 가입도 못 해요. 이번 주 주간 랭킹에서도 빠져요. 관리자 창에서 이 닉네임으로 찾아 풀 수 있어요.") },
            confirmButton = { TextButton(onClick = { vm.adminBan(r.uid, r.name, true) { reload() }; confirmBan = null }) { Text("정지", color = Ui.danger, fontWeight = FontWeight.Black) } },
            dismissButton = { TextButton(onClick = { confirmBan = null }) { Text("취소") } },
        )
    }
    val fmt = remember { java.text.SimpleDateFormat("M/d HH:mm", java.util.Locale.KOREA) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("🚩 신고 목록", fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val l = list
                when {
                    l == null -> Text("불러오는 중…", fontSize = 13.sp)
                    l.isEmpty() -> Text("처리할 신고가 없어요 🎉", fontSize = 13.sp)
                    else -> l.forEach { r ->
                        Column(
                            Modifier.fillMaxWidth().background(Ui.text.copy(alpha = 0.05f), RoundedCornerShape(12.dp)).padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text((if (r.banned) "⛔ " else "") + r.name + (if (r.reportedName.isNotBlank() && r.reportedName != r.name) "  (신고 당시: ${r.reportedName})" else ""),
                                fontWeight = FontWeight.Black, fontSize = 15.sp)
                            Text("신고 ${r.reporters}명 · " + r.reasons.entries.joinToString(" · ") { (k, v) -> "${REPORT_REASON_KO[k] ?: k} $v" } +
                                " · 최근 ${fmt.format(java.util.Date(r.lastAt))}", fontSize = 12.sp)
                            Text(listOfNotNull(r.score?.let { "${it}점" }, r.email, if (!r.exists) "탈퇴한 계정" else null).joinToString(" · "),
                                fontSize = 11.sp, color = Ui.text.copy(alpha = 0.6f))
                            if (r.gameIds.isNotEmpty()) Text("대전: " + r.gameIds.joinToString(", "), fontSize = 10.sp, color = Ui.text.copy(alpha = 0.5f))
                            Text("uid: ${r.uid}", fontSize = 10.sp, color = Ui.text.copy(alpha = 0.5f))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { vm.adminDismiss(r.uid, r.name) { reload() } }, modifier = Modifier.weight(1f)) { Text("문제없음", fontSize = 12.sp) }
                                TextButton(enabled = r.exists, onClick = { vm.adminResetName(r.uid, r.name) { reload() } }, modifier = Modifier.weight(1f)) { Text("✏️ 닉네임", fontSize = 12.sp) }
                                TextButton(enabled = r.exists && !r.banned, onClick = { confirmBan = r }, modifier = Modifier.weight(1f)) { Text("⛔ 정지", fontSize = 12.sp, color = Ui.danger) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { list = null; reload() }) { Text("새로고침") } },
        dismissButton = { TextButton(onClick = onClose) { Text("닫기") } },
    )
}

/** ⏳ 상점의 남은 판매 기간: 1분마다 다시 그림 */
@Composable
private fun saleClock(): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - now % 60_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/** ⏳ "판매 종료까지 3일 5시간" (기간이 지났으면 판매 종료 안내) */
internal fun limitedLine(a: Animal, now: Long): String {
    val until = a.saleUntil() ?: return ""
    if (!a.onSale(now)) return "⏳ " + LimitedText.ended
    val min = ((until - now) / 60_000).coerceAtLeast(1)
    val d = (min / (24 * 60)).toInt()
    val h = ((min / 60) % 24).toInt()
    val m = (min % 60).toInt()
    return "⏳ " + when {
        d > 0 -> LimitedText.leftDays(d, h)
        h > 0 -> LimitedText.leftHours(h, m)
        else -> LimitedText.leftMinutes(m)
    }
}


/** 📅 이모지는 폰에 따라 "July 17" 같은 날짜가 찍혀 나와서, 날짜 없는 달력을 직접 그린다. */
@Composable
private fun BlankCalendarIcon() {
    androidx.compose.foundation.Canvas(Modifier.size(32.dp)) {
        val w = size.width; val h = size.height
        val body = androidx.compose.ui.geometry.CornerRadius(w * 0.14f)
        val top = h * 0.14f
        // 몸통 + 빨간 머리띠
        drawRoundRect(Color(0xFFE8EEF5), androidx.compose.ui.geometry.Offset(w * 0.06f, top), androidx.compose.ui.geometry.Size(w * 0.88f, h * 0.80f), body)
        drawRoundRect(Color(0xFFFF6B6B), androidx.compose.ui.geometry.Offset(w * 0.06f, top), androidx.compose.ui.geometry.Size(w * 0.88f, h * 0.26f), body)
        drawRect(Color(0xFFFF6B6B), androidx.compose.ui.geometry.Offset(w * 0.06f, top + h * 0.13f), androidx.compose.ui.geometry.Size(w * 0.88f, h * 0.13f))
        // 고리 두 개
        for (x in listOf(0.30f, 0.70f)) drawRoundRect(
            Color(0xFF5B6475), androidx.compose.ui.geometry.Offset(w * x - w * 0.05f, h * 0.04f),
            androidx.compose.ui.geometry.Size(w * 0.10f, h * 0.20f), androidx.compose.ui.geometry.CornerRadius(w * 0.05f),
        )
        // 칸 (3×3 점) — 하나는 체크 표시처럼 색칠
        for (r in 0 until 3) for (c in 0 until 3) {
            val on = r == 1 && c == 1
            drawRoundRect(
                if (on) Color(0xFFFF9F43) else Color(0xFFB7C2D0),
                androidx.compose.ui.geometry.Offset(w * (0.20f + c * 0.22f), h * (0.48f + r * 0.15f)),
                androidx.compose.ui.geometry.Size(w * 0.16f, h * 0.10f), androidx.compose.ui.geometry.CornerRadius(w * 0.03f),
            )
        }
    }
}
