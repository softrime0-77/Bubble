// 📅 주간 랭킹 마감 전 푸시 (일요일 저녁) — 순수 함수 (테스트용으로 분리)
import { weeklyCoins } from "./rewards";

export const PUSH_LANGS = ["ko", "en", "zh", "hi", "es", "fr", "ar", "de", "pt", "ru", "ja", "th", "vi", "id", "tw"] as const;
export type PushLang = typeof PUSH_LANGS[number];

export function cleanLang(v: unknown): PushLang {
  return typeof v === "string" && (PUSH_LANGS as readonly string[]).includes(v) ? (v as PushLang) : "en";
}

/** 마감까지 남은 시간 (일요일 19시에 보내면 5시간) */
export const PUSH_HOURS_LEFT = 5;

/** 보상을 아깝게 놓친 사람: 101~150위까지 "100위까지 +N점" */
export const NEAR_MISS_LAST = 150;

export type PushKind = "top3" | "top10" | "top100" | "nearMiss" | "played";

export interface PushPlan {
  kind: PushKind;
  rank: number;
  pts: number;
  coins: number;
  /** 다음 목표 순위 (3 · 10 · 100), 없으면 null */
  goal: number | null;
  /** 목표 순위까지 필요한 점수 */
  gap: number;
  /** 목표 순위에서 받는 💰 */
  goalCoins: number;
}

/**
 * [ranked]는 이번 주 점수 높은 순으로 정렬된 점수 목록. [i]번째 사람(0부터)의 알림 종류.
 * 목표: 4~10위 → 3위, 11~100위 → 10위, 101~150위 → 100위. 목표 점수보다 1점 많으면 추월.
 */
export function pushPlan(ranked: number[], i: number): PushPlan {
  const rank = i + 1;
  const pts = ranked[i];
  const coins = pts > 0 ? weeklyCoins(rank) : 0;
  const goal = rank <= 3 ? null : rank <= 10 ? 3 : rank <= 100 ? 10 : rank <= NEAR_MISS_LAST ? 100 : null;
  const gap = goal === null ? 0 : Math.max(1, ranked[goal - 1] - pts + 1);
  const goalCoins = goal === null ? 0 : weeklyCoins(goal);
  let kind: PushKind;
  if (pts <= 0) kind = "played"; // 0점 이하는 보상이 없으므로 일반 안내
  else if (rank <= 3) kind = "top3";
  else if (rank <= 10) kind = "top10";
  else if (rank <= 100) kind = "top100";
  else if (rank <= NEAR_MISS_LAST) kind = "nearMiss";
  else kind = "played";
  return { kind, rank, pts, coins, goal, gap, goalCoins };
}

type Msg = { title: string; body: string };
type Texts = Record<PushKind, (p: PushPlan, h: number) => Msg>;

const medal = (r: number) => (r === 1 ? "🥇" : r === 2 ? "🥈" : "🥉");
const signed = (n: number) => (n > 0 ? `+${n}` : `${n}`);

const T: Record<PushLang, Texts> = {
  ko: {
    top3: (p, h) => ({ title: `${medal(p.rank)} 주간 랭킹 ${p.rank}위 지키는 중!`, body: `마감까지 ${h}시간. 이대로면 💰${p.coins}! 추격자가 따라오고 있어요 🔥` }),
    top10: (p) => ({ title: `🏆 지금 ${p.rank}위 · 💰${p.coins} 확보 중!`, body: `3위까지 +${p.gap}점! 한두 판이면 💰${p.goalCoins}에 도전할 수 있어요` }),
    top100: (p, h) => ({ title: `🎁 지금 ${p.rank}위 · 💰${p.coins} 받을 수 있어요`, body: `10위까지 +${p.gap}점! 마감 ${h}시간 전, 한 판 더? 🫧` }),
    nearMiss: (p) => ({ title: `😿 아깝다! 지금 ${p.rank}위`, body: `100위까지 딱 +${p.gap}점. 한 판만 이기면 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ 주간 랭킹 마감 ${h}시간 전!`, body: `이번 주 ${signed(p.pts)}점. 다음 주엔 0점부터 다시 시작해요 🐹` }),
  },
  en: {
    top3: (p, h) => ({ title: `${medal(p.rank)} Holding #${p.rank} in the weekly ranking!`, body: `${h}h left. Finish here for 💰${p.coins}! Rivals are closing in 🔥` }),
    top10: (p) => ({ title: `🏆 You're #${p.rank} · 💰${p.coins} secured!`, body: `+${p.gap} pts to reach #3! A game or two for 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 You're #${p.rank} · 💰${p.coins} on the way`, body: `+${p.gap} pts to the TOP 10! ${h}h left — one more game? 🫧` }),
    nearMiss: (p) => ({ title: `😿 So close! You're #${p.rank}`, body: `Just +${p.gap} pts to the TOP 100. One win for 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ Weekly ranking ends in ${h}h!`, body: `${signed(p.pts)} pts this week. Next week everyone restarts at 0 🐹` }),
  },
  zh: {
    top3: (p, h) => ({ title: `${medal(p.rank)} 正在守住每周排行第 ${p.rank} 名！`, body: `距截止还有 ${h} 小时，保持就能得 💰${p.coins}！追兵来了 🔥` }),
    top10: (p) => ({ title: `🏆 目前第 ${p.rank} 名 · 已锁定 💰${p.coins}！`, body: `再 +${p.gap} 分进前 3！一两局就能挑战 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 目前第 ${p.rank} 名 · 可得 💰${p.coins}`, body: `再 +${p.gap} 分进前 10！还剩 ${h} 小时，再来一局？🫧` }),
    nearMiss: (p) => ({ title: `😿 好可惜！目前第 ${p.rank} 名`, body: `离前 100 只差 +${p.gap} 分，赢一局就有 💰${p.goalCoins}！` }),
    played: (p, h) => ({ title: `⏰ 每周排行还有 ${h} 小时截止！`, body: `本周 ${signed(p.pts)} 分。下周从 0 分重新开始 🐹` }),
  },
  hi: {
    top3: (p, h) => ({ title: `${medal(p.rank)} साप्ताहिक रैंकिंग में #${p.rank} पर टिके हैं!`, body: `${h} घंटे बाकी। ऐसे ही रहे तो 💰${p.coins}! पीछे वाले आ रहे हैं 🔥` }),
    top10: (p) => ({ title: `🏆 आप #${p.rank} पर · 💰${p.coins} पक्के!`, body: `#3 तक +${p.gap} अंक! एक-दो गेम में 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 आप #${p.rank} पर · 💰${p.coins} मिल सकते हैं`, body: `TOP 10 तक +${p.gap} अंक! ${h} घंटे बाकी, एक गेम और? 🫧` }),
    nearMiss: (p) => ({ title: `😿 बस थोड़ा सा! आप #${p.rank} पर`, body: `TOP 100 तक सिर्फ़ +${p.gap} अंक। एक जीत = 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ साप्ताहिक रैंकिंग ${h} घंटे में खत्म!`, body: `इस हफ़्ते ${signed(p.pts)} अंक। अगले हफ़्ते सब 0 से शुरू 🐹` }),
  },
  es: {
    top3: (p, h) => ({ title: `${medal(p.rank)} ¡Defiendes el #${p.rank} semanal!`, body: `Quedan ${h} h. ¡Así ganas 💰${p.coins}! Te están alcanzando 🔥` }),
    top10: (p) => ({ title: `🏆 Vas #${p.rank} · ¡💰${p.coins} asegurados!`, body: `¡+${p.gap} pts para el #3! Una o dos partidas por 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 Vas #${p.rank} · ganarías 💰${p.coins}`, body: `¡+${p.gap} pts para el TOP 10! Quedan ${h} h, ¿otra partida? 🫧` }),
    nearMiss: (p) => ({ title: `😿 ¡Casi! Vas #${p.rank}`, body: `Solo +${p.gap} pts para el TOP 100. ¡Una victoria = 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ ¡El ranking semanal termina en ${h} h!`, body: `${signed(p.pts)} pts esta semana. La próxima todos empiezan en 0 🐹` }),
  },
  fr: {
    top3: (p, h) => ({ title: `${medal(p.rank)} Tu tiens la ${p.rank}e place de la semaine !`, body: `Encore ${h} h. Reste là pour 💰${p.coins} ! On te talonne 🔥` }),
    top10: (p) => ({ title: `🏆 Tu es #${p.rank} · 💰${p.coins} assurés !`, body: `+${p.gap} pts pour le #3 ! Une ou deux parties pour 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 Tu es #${p.rank} · 💰${p.coins} à gagner`, body: `+${p.gap} pts pour le TOP 10 ! Encore ${h} h, une partie de plus ? 🫧` }),
    nearMiss: (p) => ({ title: `😿 Si près ! Tu es #${p.rank}`, body: `Juste +${p.gap} pts pour le TOP 100. Une victoire = 💰${p.goalCoins} !` }),
    played: (p, h) => ({ title: `⏰ Le classement hebdo finit dans ${h} h !`, body: `${signed(p.pts)} pts cette semaine. La semaine prochaine, tout le monde repart de 0 🐹` }),
  },
  ar: {
    top3: (p, h) => ({ title: `${medal(p.rank)} أنت تحافظ على المركز #${p.rank} أسبوعيًا!`, body: `باقٍ ${h} ساعات. ابقَ هكذا لتحصل على 💰${p.coins}! المنافسون يقتربون 🔥` }),
    top10: (p) => ({ title: `🏆 أنت #${p.rank} · 💰${p.coins} مضمونة!`, body: `+${p.gap} نقطة للمركز #3! جولة أو اثنتان لـ 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 أنت #${p.rank} · يمكنك ربح 💰${p.coins}`, body: `+${p.gap} نقطة لأفضل 10! باقٍ ${h} ساعات، جولة أخرى؟ 🫧` }),
    nearMiss: (p) => ({ title: `😿 قريب جدًا! أنت #${p.rank}`, body: `فقط +${p.gap} نقطة لأفضل 100. فوز واحد = 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ الترتيب الأسبوعي ينتهي بعد ${h} ساعات!`, body: `${signed(p.pts)} نقطة هذا الأسبوع. الأسبوع القادم يبدأ الجميع من 0 🐹` }),
  },
  de: {
    top3: (p, h) => ({ title: `${medal(p.rank)} Du hältst Platz ${p.rank} der Woche!`, body: `Noch ${h} Std. So bleiben = 💰${p.coins}! Die Verfolger kommen 🔥` }),
    top10: (p) => ({ title: `🏆 Du bist #${p.rank} · 💰${p.coins} sicher!`, body: `+${p.gap} Pkt bis Platz 3! Ein, zwei Spiele für 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 Du bist #${p.rank} · 💰${p.coins} drin`, body: `+${p.gap} Pkt bis zur TOP 10! Noch ${h} Std. – noch ein Spiel? 🫧` }),
    nearMiss: (p) => ({ title: `😿 Knapp! Du bist #${p.rank}`, body: `Nur +${p.gap} Pkt bis zur TOP 100. Ein Sieg = 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ Wochenrangliste endet in ${h} Std.!`, body: `${signed(p.pts)} Pkt diese Woche. Nächste Woche starten alle bei 0 🐹` }),
  },
  pt: {
    top3: (p, h) => ({ title: `${medal(p.rank)} Segurando o #${p.rank} da semana!`, body: `Faltam ${h} h. Assim você ganha 💰${p.coins}! Estão te alcançando 🔥` }),
    top10: (p) => ({ title: `🏆 Você está em #${p.rank} · 💰${p.coins} garantidos!`, body: `+${p.gap} pts para o #3! Uma ou duas partidas por 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 Você está em #${p.rank} · 💰${p.coins} a caminho`, body: `+${p.gap} pts para o TOP 10! Faltam ${h} h, mais uma? 🫧` }),
    nearMiss: (p) => ({ title: `😿 Quase! Você está em #${p.rank}`, body: `Só +${p.gap} pts para o TOP 100. Uma vitória = 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ O ranking semanal termina em ${h} h!`, body: `${signed(p.pts)} pts nesta semana. Na próxima todos recomeçam do 0 🐹` }),
  },
  ru: {
    top3: (p, h) => ({ title: `${medal(p.rank)} Держите #${p.rank} в недельном рейтинге!`, body: `Осталось ${h} ч. Так держать — 💰${p.coins}! Соперники догоняют 🔥` }),
    top10: (p) => ({ title: `🏆 Вы #${p.rank} · 💰${p.coins} в кармане!`, body: `+${p.gap} очк. до #3! Пара боёв — и 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 Вы #${p.rank} · можно получить 💰${p.coins}`, body: `+${p.gap} очк. до ТОП-10! Осталось ${h} ч. — ещё бой? 🫧` }),
    nearMiss: (p) => ({ title: `😿 Совсем рядом! Вы #${p.rank}`, body: `Всего +${p.gap} очк. до ТОП-100. Одна победа = 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ Недельный рейтинг закончится через ${h} ч.!`, body: `${signed(p.pts)} очк. за неделю. Со следующей недели все начинают с 0 🐹` }),
  },
  ja: {
    top3: (p, h) => ({ title: `${medal(p.rank)} 週間ランキング${p.rank}位をキープ中！`, body: `締め切りまで${h}時間。このままなら💰${p.coins}！追い上げに注意 🔥` }),
    top10: (p) => ({ title: `🏆 いま${p.rank}位 · 💰${p.coins}確保中！`, body: `3位まであと+${p.gap}点！1〜2戦で💰${p.goalCoins}に挑戦できるよ` }),
    top100: (p, h) => ({ title: `🎁 いま${p.rank}位 · 💰${p.coins}もらえるよ`, body: `10位まであと+${p.gap}点！締め切り${h}時間前、もう1戦？🫧` }),
    nearMiss: (p) => ({ title: `😿 おしい！いま${p.rank}位`, body: `100位まであと+${p.gap}点だけ。1勝で💰${p.goalCoins}！` }),
    played: (p, h) => ({ title: `⏰ 週間ランキング締め切り${h}時間前！`, body: `今週は${signed(p.pts)}点。来週はみんな0点から再スタート 🐹` }),
  },
  th: {
    top3: (p, h) => ({ title: `${medal(p.rank)} คุณยังรักษาอันดับ #${p.rank} ประจำสัปดาห์!`, body: `เหลืออีก ${h} ชม. รักษาไว้แบบนี้รับ 💰${p.coins}! คู่แข่งไล่มาแล้ว 🔥` }),
    top10: (p) => ({ title: `🏆 ตอนนี้คุณอันดับ #${p.rank} · 💰${p.coins} อยู่ในมือ!`, body: `อีก +${p.gap} แต้มถึง #3! อีก 1–2 เกมลุ้น 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 ตอนนี้คุณอันดับ #${p.rank} · รับ 💰${p.coins} ได้`, body: `อีก +${p.gap} แต้มถึง TOP 10! เหลือ ${h} ชม. เล่นอีกตาไหม? 🫧` }),
    nearMiss: (p) => ({ title: `😿 เกือบแล้ว! คุณอันดับ #${p.rank}`, body: `อีกแค่ +${p.gap} แต้มถึง TOP 100 ชนะ 1 ครั้ง = 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ อันดับประจำสัปดาห์จะปิดในอีก ${h} ชม.!`, body: `สัปดาห์นี้ ${signed(p.pts)} แต้ม สัปดาห์หน้าทุกคนเริ่มจาก 0 ใหม่ 🐹` }),
  },
  vi: {
    top3: (p, h) => ({ title: `${medal(p.rank)} Bạn đang giữ hạng #${p.rank} tuần này!`, body: `Còn ${h} giờ. Giữ vậy để nhận 💰${p.coins}! Đối thủ đang bám sát 🔥` }),
    top10: (p) => ({ title: `🏆 Bạn đang hạng #${p.rank} · chắc chắn 💰${p.coins}!`, body: `Còn +${p.gap} điểm tới #3! Một hai trận để nhận 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 Bạn đang hạng #${p.rank} · nhận được 💰${p.coins}`, body: `Còn +${p.gap} điểm vào TOP 10! Còn ${h} giờ, thêm một trận? 🫧` }),
    nearMiss: (p) => ({ title: `😿 Suýt nữa! Bạn đang hạng #${p.rank}`, body: `Chỉ còn +${p.gap} điểm vào TOP 100. Thắng 1 trận = 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ Xếp hạng tuần kết thúc sau ${h} giờ!`, body: `Tuần này ${signed(p.pts)} điểm. Tuần sau mọi người bắt đầu lại từ 0 🐹` }),
  },
  id: {
    top3: (p, h) => ({ title: `${medal(p.rank)} Kamu bertahan di #${p.rank} minggu ini!`, body: `Sisa ${h} jam. Bertahan begini dapat 💰${p.coins}! Lawan mulai mengejar 🔥` }),
    top10: (p) => ({ title: `🏆 Kamu #${p.rank} · 💰${p.coins} sudah aman!`, body: `+${p.gap} poin lagi ke #3! Satu dua laga untuk 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 Kamu #${p.rank} · bisa dapat 💰${p.coins}`, body: `+${p.gap} poin lagi ke TOP 10! Sisa ${h} jam, satu laga lagi? 🫧` }),
    nearMiss: (p) => ({ title: `😿 Nyaris! Kamu #${p.rank}`, body: `Tinggal +${p.gap} poin ke TOP 100. Satu kemenangan = 💰${p.goalCoins}!` }),
    played: (p, h) => ({ title: `⏰ Peringkat mingguan berakhir dalam ${h} jam!`, body: `${signed(p.pts)} poin minggu ini. Minggu depan semua mulai dari 0 🐹` }),
  },
  // 번체 중국어 (대만 · 홍콩): 간체를 tools/i18n/s2tw.py로 바꿈
  tw: {
    top3: (p, h) => ({ title: `${medal(p.rank)} 正在守住每週排行第 ${p.rank} 名！`, body: `距截止還有 ${h} 小時，保持就能得 💰${p.coins}！追兵來了 🔥` }),
    top10: (p) => ({ title: `🏆 目前第 ${p.rank} 名 · 已鎖定 💰${p.coins}！`, body: `再 +${p.gap} 分進前 3！一兩局就能挑戰 💰${p.goalCoins}` }),
    top100: (p, h) => ({ title: `🎁 目前第 ${p.rank} 名 · 可得 💰${p.coins}`, body: `再 +${p.gap} 分進前 10！還剩 ${h} 小時，再來一局？🫧` }),
    nearMiss: (p) => ({ title: `😿 好可惜！目前第 ${p.rank} 名`, body: `離前 100 只差 +${p.gap} 分，贏一局就有 💰${p.goalCoins}！` }),
    played: (p, h) => ({ title: `⏰ 每週排行還有 ${h} 小時截止！`, body: `本週 ${signed(p.pts)} 分。下週從 0 分重新開始 🐹` }),
  },
};

export function pushMessage(lang: PushLang, plan: PushPlan, hoursLeft = PUSH_HOURS_LEFT): Msg {
  return T[lang][plan.kind](plan, hoursLeft);
}
