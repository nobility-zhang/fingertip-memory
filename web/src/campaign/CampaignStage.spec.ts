import { createApp, nextTick } from 'vue';
import { afterEach, describe, expect, it, vi } from 'vitest';
import type { AdventureRunView } from '../api/client';
import { lia, serin } from '../companions/catalog';
import CampaignStage from './CampaignStage.vue';

let mounted: ReturnType<typeof createApp> | null = null;

afterEach(() => {
  mounted?.unmount();
  mounted = null;
  document.body.innerHTML = '';
});

function run(
  phase: NonNullable<AdventureRunView['campaign']>['phase'] = 'preparation',
): AdventureRunView {
  return {
    id: 'run-fog',
    installationId: 'installation-fog',
    namespace: 'fm.official',
    bookId: 'fog-harbor',
    contentVersion: '1.0.0',
    contentHash: 'b'.repeat(64),
    title: '雾港来信',
    seriesId: 'starlight-brigade',
    companionKey: 'lia',
    status: 'active',
    runVersion: 4,
    sessionId: 'session-fog',
    currentNode: {
      nodeId: 'harbor.depart',
      chapterId: 'fog-day-1',
      type: 'choice',
      title: '分路',
      speaker: '旅伴',
      text: '先选路线。',
      choices: [],
    },
    deck: [],
    unlockedCharacters: ['lia', 'serin'],
    campaign: {
      rulesVersion: 'campaign-v1',
      dayId: 'day-1',
      day: 1,
      dayTitle: '雾港来信',
      phase,
      briefing: '今晚只够救一艘船。',
      preparationText: '先走访。',
      operationText: '仍有一半路线看不清。',
      strongholdText: '旅店把潮气烘暖。',
      journalPlace: '暖灯旅店',
      apMax: 3,
      apUsed: 1,
      apRemaining: 2,
      selectedTaskId: 'fog-rescue',
      preparationRouteId: 'ferryman',
      operationRouteId: '',
      activeRouteNodeId: 'harbor.depart',
      partyKeys: ['lia', 'serin'],
      availablePartyKeys: ['lia', 'serin'],
      directives: [{
        directiveId: 'lia-lamp',
        companionKey: 'lia',
        label: '莉娅 · 持灯',
        commandText: 'Keep the lamp lit until we dock.',
        commandMeaning: '让灯一直亮着，直到我们靠岸。',
        timingLabel: '持续',
        timings: ['until'],
        cost: 1,
        effectBefore: '灯提前熄灭。',
        effectAfter: '灯没有照到前半程。',
        effectUntil: '灯保持到跳板落下。',
        evidence: 'Keep the light on until we dock.',
        apLabel: '1 AP',
        inParty: true,
      }, {
        directiveId: 'serin-bell',
        companionKey: 'serin',
        label: '瑟琳 · 对铃',
        commandText: 'Ring the bell after we dock.',
        commandMeaning: '靠岸之后再敲钟。',
        timingLabel: '靠岸后',
        timings: ['before', 'after'],
        cost: 1,
        effectBefore: '早响引来雾灵。',
        effectAfter: '放下跳板。',
        effectUntil: '盖住尾音。',
        evidence: 'Ring after we dock.',
        apLabel: '1 AP',
        inParty: true,
      }],
      tasks: [{
        taskId: 'fog-rescue',
        regionId: 'fog-breakwater',
        title: '雾中失踪的送信学徒',
        brief: '两封便条。',
        deadline: '今晚',
        rewards: ['学徒的短讯'],
        missed: ['邮路'],
        sourceText: 'Ring the bell after we dock.',
        sourceTranslation: '靠岸之后敲钟。',
        preparationCost: 1,
        operationCost: 2,
        recommendedFlag: '',
        mapDelta: '明日开放两条委托。',
        available: true,
        unavailableReason: '',
      }],
      preparations: [{
        routeId: 'ferryman',
        nodeId: 'harbor.prepare-ferryman',
        label: '去旧码头问船夫',
        hint: '能听见价铃。',
        kind: 'preparation',
        cost: 1,
        clues: ['fake-bell'],
        sourceText: 'A real bell has one extra note.',
        sourceTranslation: '真铃多一个尾音。',
        row: 1,
        column: 1,
        cellType: 'event',
        icon: 'bell',
      }],
      operations: [{
        routeId: 'breakwater',
        nodeId: 'harbor.breakwater-wait',
        label: '沿外堤走',
        hint: '听得清铃。',
        kind: 'operation',
        cost: 1,
        clues: ['bell-clear'],
        sourceText: 'Listen after the second ring.',
        sourceTranslation: '听第二下之后的尾音。',
        row: 1,
        column: 2,
        cellType: 'battle',
        icon: 'bell',
      }],
      orders: [],
      incidence: '',
      report: null,
      endingId: '',
      endingTitle: '',
      letterText: '',
      letterTranslation: '',
      recollections: [],
      flags: [],
    },
    flags: {},
    createdAtMs: 1,
    updatedAtMs: 2,
  };
}

function mount(
  view: AdventureRunView,
  handlers: Record<string, (...args: unknown[]) => void> = {},
): HTMLElement {
  const root = document.createElement('div');
  document.body.append(root);
  mounted = createApp(CampaignStage, {
    run: view,
    companions: [lia, serin],
    busy: false,
    error: null,
    notice: null,
    ...handlers,
  });
  mounted.mount(root);
  return root;
}

function button(root: ParentNode, text: string): HTMLButtonElement {
  const found = [...root.querySelectorAll<HTMLButtonElement>('button')]
    .find((candidate) => candidate.textContent?.includes(text));
  if (found === undefined) {
    throw new Error(`missing button: ${text}`);
  }
  return found;
}

describe('CampaignStage', () => {
  it('shows the opening note before the map, then exposes the task map', async () => {
    const openStory = vi.fn();
    const opening = run();
    opening.campaign!.selectedTaskId = '';
    opening.campaign!.activeRouteNodeId = '';
    opening.campaign!.tasks = [];
    opening.campaign!.preparations = [];
    const root = mount(opening, { onOpenStory: openStory });
    await nextTick();

    expect(root.querySelector('.campaign-fallback')?.textContent)
      .toContain('读第一封便条');
    expect(root.querySelector('.campaign-table')).toBeNull();
    button(root, '读第一封便条').click();
    expect(openStory).toHaveBeenCalledOnce();

    mounted?.unmount();
    document.body.innerHTML = '';
    const map = run();
    map.campaign!.selectedTaskId = '';
    map.campaign!.activeRouteNodeId = 'harbor.depart';
    const mapped = mount(map);
    await nextTick();

    expect(mapped.querySelector('.campaign-table')).not.toBeNull();
    expect(mapped.querySelector('.campaign-fallback')).toBeNull();
    expect(mapped.textContent).toContain('接取今日委托');
  });

  it('shows the report screen after the settled day advances', async () => {
    const settled = run('report');
    settled.campaign!.report = {
      reportId: 'report-day-1',
      day: 1,
      taskId: 'fog-rescue',
      preparationRouteId: 'ferryman',
      operationRouteId: 'breakwater',
      incidence: 'docked',
      sourceText: 'We saw your light before we reached the pier.',
      sourceTranslation: '在到达码头之前，我们看见了你的灯。',
      letterText: '',
      letterTranslation: '',
      effects: ['after 把两艘船分开了。'],
      missed: ['邮站的快船会改走南湾'],
      nextDayTaskId: 'post-road',
      nextDayPreview: '明日会有两条邮路。',
    };
    const root = mount(settled);
    await nextTick();

    expect(root.querySelector('.campaign-report')).not.toBeNull();
    expect(root.querySelector('.campaign-stronghold')).toBeNull();
    expect(root.textContent).toContain('自动战报');
  });

  it('shows task opportunity cost and selects a contract', async () => {
    const selectTask = vi.fn();
    const root = mount(run(), { onSelectTask: selectTask });
    await nextTick();

    expect(root.querySelector('[data-campaign-step]')?.getAttribute('data-campaign-step'))
      .toBe('preparation');
    expect(root.textContent).toContain('放弃会失去');
    expect(root.textContent).toContain('Ring the bell after we dock.');
    button(root, '目标已固定').click();
    expect(selectTask).toHaveBeenCalledWith('fog-rescue');
  });

  it('turns timing text into a visible before/after choice', async () => {
    const queue = vi.fn();
    const root = mount(run('operation'), { onQueueDirective: queue });
    await nextTick();

    expect(root.textContent).toContain('共享 AP 指令席');
    const timingButtons = [...root.querySelectorAll<HTMLButtonElement>('button')]
      .filter((candidate) =>
        candidate.textContent?.trim().startsWith('after'),
      );
    expect(timingButtons).toHaveLength(1);
    timingButtons[0]!.click();
    expect(queue).toHaveBeenCalledWith('serin-bell', 'after');
    expect(root.textContent).toContain('早响引来雾灵。');
    expect(root.textContent).toContain('放下跳板。');
  });

  it('renders an isometric grid and emits the grid route when a cell is tapped', async () => {
    const selectRoute = vi.fn();
    const view = run('operation');
    view.campaign!.selectedTaskId = '';
    view.campaign!.operationRouteId = '';
    view.campaign!.activeRouteNodeId = '';
    view.campaign!.preparations = view.campaign!.preparations.map((route) => ({
      ...route,
      row: 1,
      column: 1,
      cellType: 'event',
      icon: 'bell',
      kind: 'operation',
    }));
    const root = mount(view, { onSelectRoute: selectRoute });
    await nextTick();

    const grid = root.querySelector('.battle-grid');
    expect(grid).not.toBeNull();
    expect(root.querySelectorAll('.battle-cell--goal')).toHaveLength(2);
    const prepCell = [...root.querySelectorAll<HTMLButtonElement>('.battle-cell')]
      .find((cell) => cell.textContent?.includes('外堤'))!;
    prepCell.click();
    expect(selectRoute).toHaveBeenCalledWith('breakwater');
  });

  it('shows the two active party seats and emits a formation change', async () => {
    const selectParty = vi.fn();
    const root = mount(run('operation'), { onSelectParty: selectParty });
    await nextTick();

    expect(root.textContent).toContain('伙伴编队 · 两个出战席');
    expect(root.textContent).toContain('Keep the lamp lit until we dock.');
    [...root.querySelectorAll<HTMLButtonElement>('.formation-roster button')]
      .find((candidate) => candidate.textContent?.includes('瑟琳'))!
      .click();
    expect(selectParty).toHaveBeenCalledWith(['lia']);
  });

  it('shows a changed report with the actual incidence and letter', async () => {
    const view = run('report');
    view.campaign!.incidence = 'docked';
    view.campaign!.report = {
      reportId: 'day-1',
      day: 1,
      taskId: 'fog-rescue',
      preparationRouteId: 'ferryman',
      operationRouteId: 'breakwater',
      incidence: 'docked',
      sourceText: 'We saw your light before we reached the pier.',
      sourceTranslation: '靠岸前我们看见了你的灯。',
      letterText: 'The gate opens at dawn.',
      letterTranslation: '闸门在黎明打开。',
      effects: ['船先靠岸，铃后响。'],
      missed: ['邮车绕行。'],
      nextDayTaskId: '',
      nextDayPreview: '明日开放邮路。',
    };
    view.campaign!.letterText = 'The gate opens at dawn.';
    view.campaign!.letterTranslation = '闸门在黎明打开。';
    const root = mount(view);
    await nextTick();

    expect(root.textContent).toContain('自动战报');
    expect(root.textContent).toContain('We saw your light');
    expect(root.textContent).toContain('邮车绕行');
    expect(root.textContent).toContain('进入下一日准备');
  });

  it('keeps a legacy book playable without inventing campaign data', async () => {
    const story = vi.fn();
    const view = run();
    delete view.campaign;
    const root = mount(view, { onOpenStory: story });
    await nextTick();

    expect(root.textContent).toContain('旧版固定内容');
    expect(root.querySelector('[data-campaign-step]')?.getAttribute('data-campaign-step'))
      .toBe('legacy');
    button(root, '查看剧情与战斗').click();
    expect(story).toHaveBeenCalledOnce();
  });
});
