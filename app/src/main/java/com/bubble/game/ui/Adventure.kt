package com.bubble.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bubble.game.data.Profile
import com.bubble.game.game.Side
import com.bubble.game.game.Stage
import com.bubble.game.game.Stages
import com.bubble.game.game.shownSkin

/** 🗺️ 햄스터 모험 팝업 내용: 스테이지 5개, 고른 것([open])만 이야기를 펼침 (iOS Adventure.swift와 같게) */
@Composable
fun Adventure(p: Profile, open: Int, enabled: Boolean, onOpen: (Int) -> Unit, onStart: (Int) -> Unit) {
    Text(
        if (p.stageClear >= Stages.all.size) StageText.finale else StageText.intro,
        fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = Ui.text,
    )
    Spacer(Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Stages.all.forEach { s ->
            val unlocked = Stages.open(s.n, p.stageClear)
            StageCard(s, p, expanded = unlocked && s.n == open, unlocked, enabled, onOpen = { onOpen(s.n) }, onStart = { onStart(s.n) })
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun StageCard(
    s: Stage, p: Profile, expanded: Boolean, unlocked: Boolean, enabled: Boolean, onOpen: () -> Unit, onStart: () -> Unit,
) {
    val cleared = s.n <= p.stageClear
    val shape = RoundedCornerShape(20.dp)
    // 아래쪽 스테이지를 펼쳐도 시작 버튼까지 보이게 스크롤
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(expanded) { if (expanded) { withFrameNanos {}; view.bringIntoView() } }
    Column(
        Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(view)
            .clip(shape)
            .background(Color.White)
            .border(2.dp, if (expanded) Ui.primary else Ui.text.copy(alpha = 0.1f), shape)
            .clickable(enabled = unlocked && !expanded, onClick = onOpen)
            .padding(12.dp),
    ) {
        Row(Modifier.alpha(if (unlocked) 1f else 0.5f), verticalAlignment = Alignment.CenterVertically) {
            Critter(Side.CAT, Modifier.size(48.dp), skin = s.cat)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${StageText.stage(s.n)} · ${StageText.place(s.n)}",
                    fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Black, color = Ui.text,
                )
                Text("VS ${s.cat.label}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ui.primaryDark)
                Text(
                    when {
                        cleared -> StageText.cleared
                        unlocked -> StageText.reward(s.coins, s.potions) + if (s.wraps > 0) " · 🫧${s.wraps}" else ""
                        else -> StageText.locked
                    },
                    fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.75f),
                )
            }
        }
        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Speech(StageText.cat(s.n), Color(0xFFFFF1D6))
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Speech(StageText.me(s.n), Color(0xFFFFE6F2), Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Critter(Side.HAMSTER, Modifier.size(44.dp), happy = true, skin = p.equipped.shownSkin())
            }
            Spacer(Modifier.height(8.dp))
            Text(StageText.hint(s.n), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = Ui.accent)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onStart, enabled = enabled,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ui.primary),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(if (cleared) StageText.again else StageText.start, fontSize = 17.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Speech(text: String, bg: Color, modifier: Modifier = Modifier) {
    Text(
        text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = Ui.text,
        modifier = modifier.fillMaxWidth().background(bg, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/** 🗺️ 모험 결과: 이기면 고양이의 한마디 + 보상(처음 한 번), 지면 응원. 점수는 안 바뀌므로 표시하지 않음 */
@Composable
fun StageResult(g: GameUi, won: Boolean) {
    val s = Stages.of(g.stage ?: return)
    Spacer(Modifier.height(10.dp))
    if (!won) {
        Text(StageText.lose, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = Ui.text, textAlign = TextAlign.Center)
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Critter(Side.CAT, Modifier.size(40.dp), skin = s.cat)
        Spacer(Modifier.width(8.dp))
        Speech(StageText.win(s.n), Color(0xFFFFF1D6), Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    if (g.stageCoins > 0 || g.stagePotions > 0) {
        Text(
            StageText.got(g.stageCoins, g.stagePotions) + if (g.stageWraps > 0) "\n${WrapText.title} +${g.stageWraps}" else "",
            fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Black, color = Color(0xFFC77700), textAlign = TextAlign.Center,
            modifier = Modifier.background(Color(0xFFFFF3C4), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
        )
    } else {
        Text(StageText.gotBefore, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ui.text.copy(alpha = 0.7f), textAlign = TextAlign.Center)
    }
    if (s.n == Stages.all.size) {
        Spacer(Modifier.height(8.dp))
        Text(StageText.finale, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = Ui.accent, textAlign = TextAlign.Center)
    }
}
