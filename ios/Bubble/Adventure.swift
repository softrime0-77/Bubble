import BubbleCore
import SwiftUI

/// 🗺️ 햄스터 모험 팝업 내용: 스테이지 5개, 고른 것([open])만 이야기를 펼침 (안드로이드 Adventure.kt와 같게)
struct AdventureView: View {
    let profile: Profile
    let open: Int
    let onOpen: (Int) -> Void
    let onStart: (Int) -> Void

    var body: some View {
        VStack(spacing: 8) {
            Text(profile.stageClear >= Stages.all.count ? StageText.finale : StageText.intro)
                .font(.system(size: 14, weight: .semibold)).foregroundColor(UiColor.text)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.bottom, 4)
            ForEach(Stages.all) { s in
                let unlocked = Stages.isOpen(s.n, cleared: profile.stageClear)
                StageCard(stage: s, cleared: s.n <= profile.stageClear, unlocked: unlocked, expanded: unlocked && s.n == open,
                          mySkin: profile.equipped.shownSkin, onStart: { onStart(s.n) })
                    .id("stage\(s.n)")
                    .contentShape(Rectangle())
                    .onTapGesture { if unlocked { onOpen(s.n) } }
            }
        }
    }
}

private struct StageCard: View {
    let stage: Stage
    let cleared: Bool
    let unlocked: Bool
    let expanded: Bool
    let mySkin: Animal?
    let onStart: () -> Void

    private var status: String {
        if cleared { return StageText.cleared }
        guard unlocked else { return StageText.locked }
        return StageText.reward(stage.coins, stage.potions) + (stage.wraps > 0 ? " · 🫧\(stage.wraps)" : "")
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            header.opacity(unlocked ? 1 : 0.5)
            if expanded { story }
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 20).fill(.white))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(expanded ? UiColor.primary : UiColor.text.opacity(0.1), lineWidth: 2))
    }

    private var header: some View {
        HStack(spacing: 10) {
            Critter(side: .cat, skin: stage.cat).frame(width: 48, height: 48)
            VStack(alignment: .leading, spacing: 2) {
                Text(StageText.stage(stage.n) + " · " + StageText.place(stage.n))
                    .font(.system(size: 15, weight: .black)).foregroundColor(UiColor.text)
                Text("VS " + stage.cat.label)
                    .font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.primaryDark)
                Text(status)
                    .font(.system(size: 12, weight: .bold)).foregroundColor(UiColor.text.opacity(0.75))
            }
            Spacer(minLength: 0)
        }
    }

    @ViewBuilder private var story: some View {
        StageSpeech(text: StageText.cat(stage.n), color: Color(hex: 0xFFF1D6))
        HStack(spacing: 8) {
            StageSpeech(text: StageText.me(stage.n), color: Color(hex: 0xFFE6F2))
            Critter(side: .hamster, skin: mySkin, happy: true).frame(width: 44, height: 44)
        }
        Text(StageText.hint(stage.n))
            .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.accent)
            .fixedSize(horizontal: false, vertical: true)
        Button(action: onStart) {
            Text(cleared ? StageText.again : StageText.start)
                .font(.system(size: 17, weight: .black)).foregroundColor(.white)
                .frame(maxWidth: .infinity, minHeight: 48)
                .background(RoundedRectangle(cornerRadius: 18).fill(UiColor.primary))
        }
        .buttonStyle(.plain)
    }
}

private struct StageSpeech: View {
    let text: String
    let color: Color

    var body: some View {
        Text(text)
            .font(.system(size: 14, weight: .semibold)).foregroundColor(UiColor.text)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, 12).padding(.vertical, 8)
            .background(RoundedRectangle(cornerRadius: 14).fill(color))
    }
}

/// 🗺️ 모험 결과: 이기면 고양이의 한마디 + 보상(처음 한 번), 지면 응원. 점수는 안 바뀌므로 표시하지 않음
struct StageResult: View {
    let n: Int
    let won: Bool
    let coins: Int
    let potions: Int
    let wraps: Int

    private var got: String {
        StageText.got(coins, potions) + (wraps > 0 ? "\n" + WrapText.title + " +\(wraps)" : "")
    }

    var body: some View {
        VStack(spacing: 8) {
            if won { victory } else {
                Text(StageText.lose)
                    .font(.system(size: 15, weight: .bold)).foregroundColor(UiColor.text).multilineTextAlignment(.center)
            }
        }
    }

    @ViewBuilder private var victory: some View {
        HStack(spacing: 8) {
            Critter(side: .cat, skin: Stages.of(n).cat).frame(width: 40, height: 40)
            StageSpeech(text: StageText.win(n), color: Color(hex: 0xFFF1D6))
        }
        if coins > 0 || potions > 0 {
            Text(got)
                .font(.system(size: 17, weight: .black)).multilineTextAlignment(.center).foregroundColor(Color(hex: 0xC77700))
                .padding(.horizontal, 12).padding(.vertical, 6)
                .background(RoundedRectangle(cornerRadius: 14).fill(Color(hex: 0xFFF3C4)))
        } else {
            Text(StageText.gotBefore)
                .font(.system(size: 13, weight: .bold)).foregroundColor(UiColor.text.opacity(0.7)).multilineTextAlignment(.center)
        }
        if n == Stages.all.count {
            Text(StageText.finale)
                .font(.system(size: 14, weight: .bold)).foregroundColor(UiColor.accent).multilineTextAlignment(.center)
        }
    }
}
