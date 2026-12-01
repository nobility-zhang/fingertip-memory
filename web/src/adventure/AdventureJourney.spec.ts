import { createApp, nextTick, reactive } from 'vue';
import { afterEach, describe, expect, it, vi } from 'vitest';
import type {
  AdventureRunView,
  CampaignView,
} from '../api/client';
import { lia, portraitsFor } from '../companions/catalog';
import AdventureJourney from './AdventureJourney.vue';

function campaignView(phase: CampaignView['phase']): CampaignView {
  return {
    rulesVersion: 'campaign-v1',
    dayId: 'day-1',
    day: 1,
    dayTitle: '雾港来信',
    phase,
    briefing: '今晚只够救一艘船。',
    preparationText: '先走访。',
    operationText: '再分路。',
    strongholdText: '回旅店。',
    journalPlace: '暖灯旅店',
    apMax: 3,
    apUsed: 1,
    apRemaining: 2,
    selectedTaskId: 'fog-rescue',
    preparationRouteId: 'ferryman',
    operationRouteId: '',
    activeRouteNodeId: 'harbor.day1-report',
    partyKeys: ['lia', 'serin'],
    availablePartyKeys: ['lia', 'serin'],
    tasks: [],
    preparations: [],
    operations: [],
    directives: [],
    orders: [],
    incidence: '',
    report: null,
    endingId: '',
    endingTitle: '',
    letterText: '',
    letterTranslation: '',
    recollections: [],
    flags: [],
  };
}

function run(overrides: Partial<AdventureRunView> = {}): AdventureRunView {
  return {
    id: 'run-journey',
    installationId: 'installation-journey',
    namespace: 'fm.demo',
    bookId: 'warm-lantern',
    contentVersion: '1.0.0',
    contentHash: 'abcdef12'.repeat(8),
    title: '暖灯与失语之森',
    seriesId: 'warm-lantern',
    companionKey: 'lia',
    status: 'active',
    runVersion: 2,
    sessionId: 'session-journey',
    currentNode: {
      nodeId: 'inn.arrival',
      chapterId: 'chapter-1',
      type: 'choice',
      title: '暖灯旅店',
      speaker: '',
      text: '信纸边缘又淡了一角。',
      choices: [{ choiceId: 'prepare', label: '拿起暖灯，准备出发' }],
    },
    deck: [
      'companion-guard',
      'traveler-strike',
      'ember-rune',
      'observe-signpost',
      'traveler-strike',
      'companion-guard',
      'herb-pouch',
      'traveler-strike',
      'ember-rune',
      'party-strike',
      'companion-guard',
      'party-strike',
    ],
    unlockedCharacters: ['lia', 'serin'],
    flags: {},
    createdAtMs: 1,
    updatedAtMs: 2,
    ...overrides,
  };
}

let mountedApp: ReturnType<typeof createApp> | null = null;

afterEach(() => {
  mountedApp?.unmount();
  mountedApp = null;
  document.body.innerHTML = '';
});

function mountJourney(
  adventure: AdventureRunView,
  handlers: Record<string, (...args: unknown[]) => void> = {},
): HTMLElement {
  const root = document.createElement('div');
  document.body.append(root);
  mountedApp = createApp(AdventureJourney, {
    run: adventure,
    companion: lia,
    loading: false,
    busy: false,
    error: null,
    notice: null,
    ...handlers,
  });
  mountedApp.mount(root);
  return root;
}

function buttonByText(root: ParentNode, text: string): HTMLButtonElement {
  return [...root.querySelectorAll<HTMLButtonElement>('button')].find(
    (button) => button.textContent?.includes(text),
  )!;
}

describe('AdventureJourney', () => {
  it('returns to the campaign report and map when day actions complete', async () => {
    const finishDay = vi.fn();
    const nextDay = vi.fn();
    const current = reactive(run({
      currentNode: {
        nodeId: 'harbor.day1-report',
        chapterId: 'fog-day-1',
        type: 'chapter-end',
        title: '第一日战报',
        speaker: '港务长',
        text: '港务钟慢了一拍。',
        choices: [],
      },
    }));
    current.campaign = campaignView('stronghold');
    Object.assign(current.campaign!, {
      report: {
        reportId: 'report-day-1',
        day: 1,
        taskId: 'fog-rescue',
        preparationRouteId: 'ferryman',
        operationRouteId: 'breakwater',
        incidence: 'docked',
        sourceText: 'We saw your light.',
        sourceTranslation: '我们看见了你的灯。',
        letterText: '',
        letterTranslation: '',
        effects: [],
        missed: [],
        nextDayTaskId: '',
        nextDayPreview: '',
      },
    });
    const root = mountJourney(current, {
      onFinishDay: finishDay,
      onNextDay: nextDay,
    });
    await nextTick();

    buttonByText(root, '收好笔记，结算战报').click();
    expect(finishDay).toHaveBeenCalledOnce();
    current.campaign = { ...current.campaign, phase: 'report' };
    await nextTick();
    expect(root.querySelector('.campaign-report')).not.toBeNull();

    buttonByText(root, '进入下一日准备').click();
    await nextTick();
    expect(nextDay).toHaveBeenCalledOnce();
    current.campaign = {
      ...current.campaign,
      phase: 'preparation',
      selectedTaskId: '',
      preparationRouteId: '',
      activeRouteNodeId: 'harbor.day2-map',
    };
    current.currentNode = {
      ...current.currentNode,
      nodeId: 'harbor.day2-map',
      type: 'choice',
    };
    await nextTick();
    expect(root.querySelector('.campaign-table')).not.toBeNull();
  });

  it('shows the authored ending choices instead of leaving the report on top', async () => {
    const openEpilogue = vi.fn();
    const nextDay = vi.fn();
    const choose = vi.fn();
    const current = reactive(run({
      currentNode: {
        nodeId: 'harbor.day3-finale',
        chapterId: 'fog-day-3',
        type: 'chapter-end',
        title: '雾后仍有回信',
        speaker: '',
        text: '雾散了，码头开放。',
        choices: [{
          choiceId: 'ending-harbor-open',
          label: '收下港务站的开放回信',
        }],
      },
    }));
    current.campaign = campaignView('report');
    Object.assign(current.campaign, {
      report: {
        reportId: 'report-day-3',
        day: 3,
        taskId: 'two-ships',
        preparationRouteId: 'harbor-master',
        operationRouteId: 'both-ships',
        incidence: 'lit',
        sourceText: 'Ring after the mail boat docks.',
        sourceTranslation: '邮船靠岸后敲钟。',
        letterText: 'The fog lifts. The pier is open.',
        letterTranslation: '雾散了，码头开放。',
        effects: ['两艘船都进了港。'],
        missed: [],
        nextDayTaskId: '',
        nextDayPreview: '',
      },
    });
    const root = mountJourney(current, {
      onOpenEpilogue: openEpilogue,
      onNextDay: nextDay,
      onChoose: choose,
    });
    await nextTick();

    buttonByText(root, '进入下一日准备').click();
    expect(nextDay).toHaveBeenCalledOnce();
    current.campaign = {
      ...current.campaign,
      phase: 'epilogue',
      endingId: 'harbor-open',
      endingTitle: '雾后仍有回信',
    };
    await nextTick();
    buttonByText(root, '查看结局回信').click();
    expect(openEpilogue).toHaveBeenCalledOnce();
    current.currentNode = {
      ...current.currentNode,
      nodeId: 'harbor.day3-finale',
      type: 'chapter-end',
      choices: [{
        choiceId: 'ending-harbor-open',
        label: '收下港务站的开放回信',
      }],
    };
    await nextTick();
    expect(root.querySelector('.campaign-report')).toBeNull();
    expect(root.textContent).toContain('收下港务站的开放回信');
    buttonByText(root, '收下港务站的开放回信').click();
    expect(choose).toHaveBeenCalledWith('ending-harbor-open');

    root.remove();
    document.body.innerHTML = '';
    const resumed = mountJourney(current, {
      onOpenEpilogue: openEpilogue,
      onChoose: choose,
    });
    await nextTick();
    expect(resumed.querySelector('.campaign-report')).toBeNull();
    expect(resumed.textContent).toContain('收下港务站的开放回信');
  });

  it('returns from a grid event to the same map checkpoint', async () => {
    const current = reactive(run({
      currentNode: {
        nodeId: 'harbor.prepare-ferryman',
        chapterId: 'fog-day-1',
        type: 'dialogue',
        title: '旧码头的船夫',
        speaker: '船夫',
        text: '真铃有一声尾音。',
        choices: [],
      },
    }));
    current.campaign = campaignView('operation');
    current.campaign.selectedTaskId = 'fog-rescue';
    current.campaign.preparationRouteId = 'ferryman';
    current.campaign.activeRouteNodeId = 'harbor.prepare-ferryman';
    current.runVersion = 6;
    current.campaign = {
      ...current.campaign,
      phase: 'preparation',
      activeRouteNodeId: '',
    };
    current.runVersion = 7;
    const root = mountJourney(current);
    await nextTick();

    expect(root.querySelector('.journey-copy')).not.toBeNull();
    expect(root.textContent).toContain('真铃有一声尾音');
    current.runVersion = 8;
    current.currentNode = {
      ...current.currentNode,
      nodeId: 'harbor.second-note',
    };
    await nextTick();
    expect(root.querySelector('.journey-copy')).not.toBeNull();
  });

  it('renders the fixed package version and emits a real choice', async () => {
    const choose = vi.fn();
    const root = mountJourney(run(), { onChoose: choose });
    await nextTick();

    const scene = root.querySelector<HTMLElement>('.adventure-journey');
    expect(scene?.dataset.contentVersion).toBe('1.0.0');
    expect(scene?.dataset.contentHash).toHaveLength(64);
    expect(root.textContent).toContain('abcdef12');
    buttonByText(root, '拿起暖灯').click();
    expect(choose).toHaveBeenCalledWith('prepare');
  });

  it('moves through camp and completes from the chapter-end checkpoint', async () => {
    const advance = vi.fn();
    const complete = vi.fn();
    const replay = vi.fn();
    const root = mountJourney(run({
      currentNode: {
        nodeId: 'camp.fire',
        chapterId: 'chapter-1',
        type: 'camp',
        title: '营火',
        speaker: '旅伴',
        text: '营火把路标照得清清楚楚。',
        choices: [],
      },
    }), {
      onAdvance: advance,
      onComplete: complete,
    });
    await nextTick();

    expect(root.textContent).toContain('莉娅');
    buttonByText(root, '在营火旁收好笔记').click();
    expect(advance).toHaveBeenCalledOnce();

    mountedApp?.unmount();
    document.body.innerHTML = '';
    const ending = mountJourney(run({
      runVersion: 8,
      currentNode: {
        nodeId: 'chapter1.end',
        chapterId: 'chapter-1',
        type: 'chapter-end',
        title: '第一章完成',
        speaker: '',
        text: '第一段旅途已经写入存档。',
        choices: [],
      },
    }), { onComplete: complete, onReplay: replay });
    await nextTick();
    buttonByText(ending, '完成当前章节').click();
    expect(complete).toHaveBeenCalledOnce();
    buttonByText(ending, '从窗边重开一局').click();
    expect(replay).toHaveBeenCalledOnce();
  });

  it('uses dedicated chapter scene art outside the inn', async () => {
    const forest = mountJourney(run({
      currentNode: {
        nodeId: 'forest.signpost',
        chapterId: 'chapter-1',
        type: 'choice',
        title: '失语之森',
        speaker: '',
        text: '两道路痕都通向溪桥。',
        choices: [{ choiceId: 'cross', label: '沿旧路前进' }],
      },
    }));
    await nextTick();
    expect(
      forest.querySelector<HTMLElement>('.adventure-journey')?.style
        .getPropertyValue('--scene-background'),
    ).toContain('forest-path');

    mountedApp?.unmount();
    document.body.innerHTML = '';
    const camp = mountJourney(run({
      currentNode: {
        nodeId: 'camp.fire',
        chapterId: 'chapter-1',
        type: 'camp',
        title: '营火',
        speaker: '旅伴',
        text: '营火把路标照亮。',
        choices: [],
      },
    }));
    await nextTick();
    expect(
      camp.querySelector<HTMLElement>('.adventure-journey')?.style
        .getPropertyValue('--scene-background'),
    ).toContain('camp-fire');
  });

  it('renders the coast scene, swimwear and authored tide encounter copy', async () => {
    const root = mountJourney(run({
      currentNode: {
        nodeId: 'coast.tide-guardian',
        chapterId: 'coast-1',
        type: 'encounter',
        title: '潮汛石阶',
        speaker: '莉娅',
        text: '潮水拍过旧石阶。',
        encounterId: 'tide-guardian',
        encounterName: '潮汐守卫',
        sceneId: 'coast-tidepools',
        costumeId: 'beach-swimwear',
        choices: [],
      },
    }));
    await nextTick();

    const scene = root.querySelector<HTMLElement>('.adventure-journey');
    expect(scene?.dataset.sceneId).toBe('coast-tidepools');
    expect(scene?.dataset.costumeId).toBe('beach-swimwear');
    expect(scene?.style.getPropertyValue('--scene-background'))
      .toContain('coast-tidepools');
    expect(root.querySelector<HTMLImageElement>('.companion-portrait img')
      ?.getAttribute('src')).toBe(portraitsFor(lia, 'beach-swimwear').concern);
    expect(root.textContent).toContain('潮汐浅滩 · 遭遇');
    expect(root.textContent).toContain('开始潮汐浅滩战斗');
    expect(root.textContent).toContain('潮汐守卫');
  });

  it('renders authored Fina portraits, camp switching and a three-choice reward', async () => {
    const selectCompanion = vi.fn();
    const claimReward = vi.fn();
    const root = mountJourney(run({
      companionKey: 'serin',
      unlockedCharacters: ['lia', 'serin', 'fina'],
      currentNode: {
        nodeId: 'chapter2.arrival',
        chapterId: 'chapter-2',
        type: 'dialogue',
        title: '塔下的新同伴',
        speaker: '菲妮',
        portraitCharacterId: 'fina',
        text: '菲妮摊开地图。',
        choices: [],
      },
    }), {
      onSelectCompanion: selectCompanion,
      onClaimReward: claimReward,
    });
    await nextTick();

    expect(root.querySelector('[data-companion="fina"]')).not.toBeNull();
    expect(root.textContent).toContain('菲妮');

    mountedApp?.unmount();
    document.body.innerHTML = '';
    const reward = mountJourney(run({
      rewardOffer: {
        offerId: 'offer-1',
        nodeId: 'chapter2.bridge',
        choices: [
          {
            choiceId: 'herb-pouch',
            cardDefinitionId: 'herb-pouch',
            name: '采药包',
            description: '回复 4 点生命。',
          },
          {
            choiceId: 'observe-signpost',
            cardDefinitionId: 'observe-signpost',
            name: '观察路标',
            description: '抽 1 张牌。',
          },
          {
            choiceId: 'party-strike',
            cardDefinitionId: 'party-strike',
            name: '旅团合击',
            description: '造成 10 点伤害。',
          },
        ],
      },
      currentNode: {
        nodeId: 'chapter2.bridge',
        chapterId: 'chapter-2',
        type: 'encounter',
        title: '钟摆守卫',
        speaker: '',
        text: '战斗结束。',
        encounterId: 'clockwork-sentinel',
        choices: [],
      },
    }), { onClaimReward: claimReward });
    await nextTick();
    buttonByText(reward, '旅团合击').click();
    expect(claimReward).toHaveBeenCalledWith('party-strike');

    mountedApp?.unmount();
    document.body.innerHTML = '';
    const camp = mountJourney(run({
      companionKey: 'serin',
      unlockedCharacters: ['lia', 'serin', 'fina'],
      currentNode: {
        nodeId: 'chapter2.camp',
        chapterId: 'chapter-2',
        type: 'camp',
        title: '塔外营地',
        speaker: '旅伴',
        text: '选择带队伙伴。',
        choices: [],
      },
    }), { onSelectCompanion: selectCompanion });
    await nextTick();
    buttonByText(camp, '菲妮').click();
    expect(selectCompanion).toHaveBeenCalledWith('fina');
  });

  it('renders a package character, costume and scene without a built-in branch', async () => {
    const portraits = Object.fromEntries(
      ['neutral', 'welcome', 'cheer', 'concern', 'relief', 'surprise']
        .map((expression) => [
          expression,
          `assets/characters/nora/wind-courier/${expression}.png`,
        ]),
    );
    const root = mountJourney(run({
      title: '风车邮路',
      bookId: 'windmill-post',
      installationId: 'installation-windmill',
      companionKey: 'lia',
      unlockedCharacters: ['lia', 'serin', 'nora'],
      characters: [{
        characterKey: 'nora',
        installationId: 'installation-windmill',
        name: '诺拉',
        epithet: '逆风邮路的年轻信使',
        description: '熟悉每一阵会改变路标方向的风。',
        age: 15,
        defaultCostumeId: 'wind-courier',
        costumes: {
          'wind-courier': portraits,
        },
        dialogue: {
          welcome: '风向正好。',
          again: '下一次再送。',
          rest: '邮站会等到明天。',
          training: '先看路标，再迈步。',
          practice: '这次算熟悉路线。',
          result: '信送到了。',
        },
        skill: {
          name: '顺风投递',
          description: '对首个敌人造成 6 点伤害。',
          type: 'damage',
          amount: 6,
        },
      }],
      scenes: [{
        sceneId: 'windmill-road',
        name: '风车邮路',
        background: 'assets/scenes/windmill-road.jpg',
        battleTheme: 'bridge',
      }],
      currentNode: {
        nodeId: 'windmill.meet',
        chapterId: 'windmill-post-chapter',
        type: 'dialogue',
        title: '路中央的信使',
        speaker: '诺拉',
        portraitCharacterId: 'nora',
        costumeId: 'wind-courier',
        sceneId: 'windmill-road',
        text: '深青短发的信使从麦田边跑来。',
        choices: [],
      },
    }));
    await nextTick();

    const scene = root.querySelector<HTMLElement>('.adventure-journey');
    expect(scene?.dataset.sceneId).toBe('windmill-road');
    expect(scene?.dataset.costumeId).toBe('wind-courier');
    expect(scene?.style.getPropertyValue('--scene-background')).toContain(
      '/api/v1/content-packages/installation-windmill/assets/'
        + 'assets/scenes/windmill-road.jpg',
    );
    const portrait = root.querySelector<HTMLElement>(
      '[data-companion="nora"]',
    );
    expect(portrait?.dataset.costumeId).toBe('wind-courier');
    expect(portrait?.querySelector('img')?.getAttribute('src')).toContain(
      'assets/characters/nora/wind-courier/cheer.png',
    );
    expect(root.textContent).toContain('诺拉');
  });

  it('plays authored window dialogue in sequence and only shows choices at the last line', async () => {
    const choose = vi.fn();
    const root = mountJourney(run({
      currentNode: {
        nodeId: 'inn.arrival',
        chapterId: 'chapter-1',
        type: 'choice',
        title: '暖灯旅店',
        speaker: '',
        text: '旧版纯文本。',
        sceneId: 'inn-warm-lantern',
        lines: [
          {
            lineId: 'c1-inn-001',
            speaker: 'narration',
            text: '铜铃响了三下。',
          },
          {
            lineId: 'c1-lia-001',
            speaker: 'lia',
            portraitCharacterId: 'lia',
            text: '去年我走丢的时候，只看得见这一扇窗。',
            stage: { lia: 'right', light: 'window-lamp' },
          },
          {
            lineId: 'c1-serin-001',
            speaker: 'serin',
            portraitCharacterId: 'serin',
            text: '第三截绳子，拉一下就断。',
            stage: { lia: 'right', serin: 'left', prop: 'red-string' },
          },
        ],
        choices: [
          { choiceId: 'keep-lamp', label: '把灯留在窗边' },
          { choiceId: 'carry-lamp', label: '提灯同行' },
        ],
      },
    }), { onChoose: choose });
    await nextTick();

    expect(root.querySelector('[data-testid="bridge-battle"]')).toBeNull();
    expect(root.textContent).toContain('铜铃响了三下');
    expect(root.querySelector('.choice-list')).toBeNull();
    expect(root.querySelector('.cast-lia')).not.toBeNull();
    expect(root.querySelector('.cast-serin')).not.toBeNull();

    const advance = [...root.querySelectorAll<HTMLButtonElement>('button')]
      .find((button) => button.textContent?.includes('继续'))!;
    advance.click();
    await nextTick();
    expect(root.querySelector('[data-line-id="c1-lia-001"]')).not.toBeNull();
    expect(root.textContent).toContain('只看得见这一扇窗');
    const secondAdvance = [...root.querySelectorAll<HTMLButtonElement>('button')]
      .find((button) => button.textContent?.includes('继续'))!;
    secondAdvance.click();
    await nextTick();

    document.dispatchEvent(new KeyboardEvent('keydown', {
      key: 'Enter',
      bubbles: true,
    }));
    expect(root.querySelector('[data-line-id="c1-serin-001"]')).not.toBeNull();
    expect(root.textContent).toContain('第三截绳子');
    expect(root.querySelector('.red-string')).not.toBeNull();
    expect(root.querySelector('.choice-list')).not.toBeNull();
    buttonByText(root, '把灯留在窗边').click();
    expect(choose).toHaveBeenCalledWith('keep-lamp');
  });
  it('replays the authored script one line at a time and shows the real two-character cast', async () => {
    const choose = vi.fn();
    const root = mountJourney(run({
      currentNode: {
        nodeId: 'inn.arrival',
        chapterId: 'chapter-1',
        type: 'choice',
        title: '暖灯旅店',
        speaker: '',
        text: '旧版纯文本。',
        sceneId: 'inn-warm-lantern',
        lines: [
          {
            lineId: 'c1-inn-001',
            speaker: 'narration',
            text: '打烊后的旅店只剩炭火噼啪。窗外的雾里响起铜铃，一下，两下，三下。',
            stage: {  sceneId: 'inn-warm-lantern', light: 'window-bell' },
          },
          {
            lineId: 'c1-window-001',
            speaker: 'lia',
            portraitCharacterId: 'lia',
            text: '去年我走丢的时候，从桥上只看得见这一扇窗。',
            stage: { sceneId: 'inn-warm-lantern', lia: 'right', serin: 'far-right' },
          },
          {
            lineId: 'c1-window-002',
            speaker: 'serin',
            portraitCharacterId: 'serin',
            text: '我下午摸过桥栏。第三截绳子，拉一下就断。',
            stage: { sceneId: 'inn-warm-lantern', lia: 'right', serin: 'left', prop: 'red-string' },
          },
        ],
        choices: [
          { choiceId: 'keep-lamp', label: '把灯留在窗边' },
          { choiceId: 'carry-lamp', label: '提灯同行' },
        ],
      },
    }), { onChoose: choose });
    await nextTick();
    expect(root.textContent).toContain('打烊后的旅店只剩炭火噼啪');
    expect(root.querySelector('.cast-lia')).not.toBeNull();
    expect(root.querySelector('.cast-serin')).not.toBeNull();
    expect(root.querySelector('.choice-list')).toBeNull();
  });
});
