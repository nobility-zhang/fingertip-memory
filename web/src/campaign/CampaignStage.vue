<script setup lang="ts">
import { computed } from 'vue';
import {
  ArrowLeftRight,
  ArrowRight,
  Bell,
  BookOpen,
  ChevronRight,
  Clock3,
  Flame,
  Flag,
  Gem,
  Lightbulb,
  Map,
  Send,
  Shield,
  Sparkles,
  Swords,
  Users,
} from '@lucide/vue';
import type {
  AdventureRunView,
  CampaignDirectiveView,
  CampaignReportView,
  CampaignRouteView,
} from '../api/contracts';
import type { CompanionProfile } from '../companions/catalog';
import CompanionPortrait from '../companions/CompanionPortrait.vue';
import {
  campaignCanQueue,
  campaignOpeningPending,
  campaignPhaseLabel,
  campaignStep,
  orderPreview,
  reportHasMissed,
  routeAvailability,
  routeCellKindLabel,
  isAdjacentGridCell,
  taskSignal,
  type CampaignOrderPreview,
} from './model';
import { campaignForRun } from './runtime';

const props = withDefaults(
  defineProps<{
    run: AdventureRunView;
    companions: CompanionProfile[];
    reduceMotion?: boolean;
    busy: boolean;
    error: string | null;
    notice: string | null;
  }>(),
  {
    reduceMotion: false,
  },
);

const emit = defineEmits<{
  'select-task': [taskId: string];
  'select-route': [routeId: string];
  'select-party': [partyKeys: string[]];
  'start-operation': [];
  'queue-directive': [
    directiveId: string,
    timing: 'before' | 'after' | 'until',
  ];
  'enter-stronghold': [];
  'enter-steady': [];
  'finish-day': [incidence: string];
  'next-day': [];
  'open-epilogue': [];
  'select-companion': [companionKey: string];
  'open-story': [];
  'open-report': [];
  'classic-study': [];
}>();

const campaign = computed(() => campaignForRun(props.run));
const step = computed(() => campaignStep(campaign.value, props.run));
const node = computed(() => props.run.currentNode);
const companionById = computed(() =>
  Object.fromEntries(props.companions.map((item) => [item.id, item]),
));
const selectedTask = computed(() =>
  campaign.value.tasks.find(
    (task) => task.taskId === campaign.value.selectedTaskId,
  ),
);
const showOpening = computed(() => campaignOpeningPending(campaign.value));
const taskSignals = computed(() =>
  campaign.value.tasks.map((task) => taskSignal(task, campaign.value.flags)),
);
const activeCompanions = computed(() => {
  const candidates = campaign.value.partyKeys.length > 0
    ? campaign.value.partyKeys
    : [props.run.companionKey];
  return [...new Set(candidates)]
    .map((key) => companionById.value[key])
    .filter((item): item is CompanionProfile => item !== undefined);
});
const partySeats = computed(() =>
  campaign.value.partyKeys.length > 0
    ? campaign.value.partyKeys
    : campaign.value.directives
        .map((directive) => directive.companionKey)
        .filter((key, index, keys) => keys.indexOf(key) === index)
        .slice(0, 2),
);
const rosterCompanions = computed(() =>
  campaign.value.availablePartyKeys
    .map((key) => companionById.value[key])
    .filter((item): item is CompanionProfile => item !== undefined),
);
const readyOrders = computed(() =>
  campaign.value.orders.filter((order) => order.status === 'queued'),
);
const activeRoute = computed(() =>
  [...campaign.value.operations, ...campaign.value.preparations].find(
    (route) => route.nodeId === campaign.value.activeRouteNodeId,
  ),
);
const mapRoutes = computed(() =>
  campaign.value.phase === 'operation'
    && campaign.value.preparationRouteId === ''
    ? campaign.value.preparations
    : [...campaign.value.preparations, ...campaign.value.operations],
);
function canStepTo(route: CampaignRouteView): boolean {
  if (campaign.value.phase === 'operation'
      && campaign.value.preparationRouteId !== ''
      && route.kind === 'preparation') {
    return false;
  }
  return isAdjacentGridCell(activeRoute.value, route);
}
interface GridCell {
  row: number;
  column: number;
  route: CampaignRouteView | undefined;
}
const routeCells = computed<GridCell[][]>(() => {
  const occupied: Record<string, CampaignRouteView> = {};
  for (const route of mapRoutes.value) {
    occupied[`${route.row}:${route.column}`] = route;
  }
  return Array.from({ length: 2 }, (_, row) =>
    Array.from({ length: 4 }, (_, column) => ({
      row,
      column,
      route: occupied[`${row}:${column}`],
    })),
  );
});
const canFinishDay = computed(
  () => campaign.value.phase === 'stronghold'
    && (node.value.type === 'camp' || node.value.type === 'chapter-end'),
);
const report = computed<CampaignReportView | null>(() => campaign.value.report);
const dayLabel = computed(() =>
  campaign.value.day > 0
    ? `第 ${campaign.value.day} 日`
    : '序章',
);
const phaseOrder = computed(() =>
  ['preparation', 'operation', 'stronghold', 'report'] as const,
);
const progressLabel = computed(() => {
  if (campaign.value.rulesVersion === 'legacy') {
    return '旧版固定内容';
  }
  return `${campaign.value.dayTitle} · ${campaign.value.journalPlace}`;
});
const phaseStateClass = (phase: typeof phaseOrder.value[number]): string => {
  const current = campaign.value.phase;
  const currentIndex = phaseOrder.value.indexOf(
    current as typeof phaseOrder.value[number],
  );
  const index = phaseOrder.value.indexOf(phase);
  if (current === 'epilogue' || current === 'completed') {
    return 'done';
  }
  if (index < currentIndex) {
    return 'done';
  }
  return index === currentIndex ? 'active' : 'pending';
};

function companionName(key: string): string {
  return companionById.value[key]?.name ?? key;
}

function routeCostClass(route: CampaignRouteView): string {
  return routeAvailability(route, campaign.value.apRemaining).disabled
    ? 'route-unavailable'
    : '';
}

function directivePreviews(
  directive: CampaignDirectiveView,
): CampaignOrderPreview[] {
  return orderPreview(directive);
}

function selectTask(taskId: string): void {
  if (props.busy) {
    return;
  }
  emit('select-task', taskId);
}

function selectRoute(routeId: string): void {
  if (props.busy) {
    return;
  }
  emit('select-route', routeId);
}

function queue(
  directive: CampaignDirectiveView,
  timing: 'before' | 'after' | 'until',
): void {
  if (props.busy || !campaignCanQueue(campaign.value, directive.directiveId)) {
    if (props.busy) {
      return;
    }
    return;
  }
  emit('queue-directive', directive.directiveId, timing);
}

function finishDay(): void {
  const incidence = campaign.value.incidence || 'missed';
  emit('finish-day', incidence);
}

function toggleParty(companionKey: string): void {
  if (props.busy) {
    return;
  }
  const current = partySeats.value;
  const next = current.includes(companionKey)
    ? current.filter((key) => key !== companionKey)
    : current.length >= 2
      ? current
      : [...current, companionKey];
  if (next.length === 0) {
    return;
  }
  emit('select-party', next);
}
</script>

<template>
  <section
    class="campaign-stage"
    :class="[
      `campaign--${campaign.phase}`,
      `campaign-step--${step.kind}`,
      { 'campaign-grid-mode': campaign.phase === 'operation' && !showOpening },
    ]"
    data-campaign-rules="campaign-v1"
    :data-campaign-phase="campaign.phase"
    :data-campaign-day="campaign.day"
    :data-campaign-step="step.kind"
  >
    <header class="campaign-ribbon">
      <button
        type="button"
        class="campaign-back"
        aria-label="保存并回到旅店"
        @click="emit('open-story')"
      >
        <BookOpen :size="17" aria-hidden="true" />
        旅记
      </button>
      <div class="campaign-heading">
        <span class="campaign-day">{{ dayLabel }}</span>
        <strong>{{ progressLabel }}</strong>
      </div>
      <nav class="campaign-phases" aria-label="行动阶段">
        <span
          v-for="phase in phaseOrder"
          :key="phase"
          class="campaign-phase"
          :class="phaseStateClass(phase)"
          :aria-current="campaign.phase === phase ? 'step' : undefined"
        >
          {{ campaignPhaseLabel(phase) }}
        </span>
      </nav>
      <span class="campaign-ap" :aria-label="`行动预算 ${campaign.apRemaining} AP`">
        <span
          v-for="index in campaign.apMax"
          :key="index"
          class="ap-bead"
          :class="{ spent: index > campaign.apRemaining }"
        ></span>
        {{ campaign.apRemaining }}/{{ campaign.apMax }} AP
      </span>
    </header>

    <div v-if="campaign.rulesVersion === 'legacy'" class="campaign-legacy">
      <p class="campaign-kicker">旧存档 · 固定版本</p>
      <h2>{{ node.title }}</h2>
      <p>{{ node.text }}</p>
      <button type="button" class="campaign-primary" @click="emit('open-story')">
        查看剧情与战斗
        <ArrowRight :size="18" aria-hidden="true" />
      </button>
      <p class="campaign-hint">
        旧书没有行动日元数据，保留原节点与合法卡牌规则。可以在剧情页继续，也可返回经典闪卡。
      </p>
    </div>

    <template v-else>
      <div v-if="error" class="campaign-message error" role="alert">{{ error }}</div>
      <div v-if="notice" class="campaign-message" role="status">{{ notice }}</div>

      <section
        v-if="campaign.phase === 'preparation' && !showOpening"
        class="campaign-table"
        aria-labelledby="campaign-map-title"
      >
        <div class="campaign-map">
          <div class="map-noise" aria-hidden="true"></div>
          <div class="region-marker marker-tide">
            <span>外堤</span>
            <strong v-if="taskSignals.length > 0">{{ taskSignals[0]!.task.title }}</strong>
          </div>
          <div class="region-marker marker-mail" aria-hidden="true">
            <span>邮路</span>
          </div>
          <div class="region-marker marker-light" aria-hidden="true">
            <span>灯塔</span>
          </div>
          <div class="map-route route-dashed" aria-hidden="true"></div>
          <div class="map-route route-lit" aria-hidden="true"></div>
          <div class="campaign-briefing">
            <p class="campaign-kicker">作战桌</p>
            <h1 id="campaign-map-title">{{ campaign.dayTitle }}</h1>
            <p>{{ campaign.briefing }}</p>
          </div>
          <div class="campaign-map-legend">
            <span><i class="legend-dot"></i>可承接</span>
            <span><i class="legend-dot dim"></i>情报不足</span>
            <span><i class="legend-shape">◇</i>委托</span>
          </div>
        </div>
        <div class="campaign-territory">
          <p class="campaign-kicker">地区与委托</p>
          <div
            v-for="signal in taskSignals"
            :key="signal.task.taskId"
            class="task-ticket"
            :class="{
              selected: signal.task.taskId === campaign.selectedTaskId,
              recommended: signal.recommended,
              unavailable: !signal.task.available,
            }"
          >
            <div class="task-stamp">
              <span>{{ signal.task.deadline }}</span>
              <strong>{{ signal.task.preparationCost + signal.task.operationCost }} AP</strong>
            </div>
            <div class="task-copy">
              <h2>{{ signal.task.title }}</h2>
              <p>{{ signal.task.brief }}</p>
              <p class="task-source">{{ signal.task.sourceText }}</p>
              <p class="task-translation">{{ signal.task.sourceTranslation }}</p>
              <dl>
                <div>
                  <dt>明天变成</dt>
                  <dd>{{ signal.task.mapDelta }}</dd>
                </div>
                <div>
                  <dt>放弃会失去</dt>
                  <dd>{{ signal.task.missed.join('、') }}</dd>
                </div>
              </dl>
              <p class="task-signal">
                <Lightbulb :size="15" aria-hidden="true" />
                {{ signal.reason }}
              </p>
            </div>
            <button
              type="button"
              class="campaign-primary"
              :disabled="busy || !signal.task.available"
              @click="selectTask(signal.task.taskId)"
            >
              {{ signal.task.taskId === campaign.selectedTaskId
                ? '目标已固定'
                : '接取今日委托' }}
              <ChevronRight :size="17" aria-hidden="true" />
            </button>
          </div>

          <div v-if="campaign.selectedTaskId" class="campaign-subpanel">
            <p class="campaign-kicker">本日准备走访 · 只选一项</p>
            <p class="campaign-subcopy">
              {{ campaign.preparationText }}
            </p>
            <div class="route-column">
              <button
                v-for="route in campaign.preparations"
                :key="route.routeId"
                type="button"
                class="route-card"
                :class="[
                  routeCostClass(route),
                  { 'route-selected': campaign.preparationRouteId === route.routeId },
                ]"
                :disabled="busy || routeAvailability(route, campaign.apRemaining).disabled"
                @click="selectRoute(route.routeId)"
              >
                <span class="route-icon">
                  <Bell :size="18" aria-hidden="true" />
                </span>
                <strong>{{ route.label }}</strong>
                <span>{{ route.hint }}</span>
                <small>{{ route.cost }} AP · {{ route.clues.join(' · ') }}</small>
              </button>
            </div>
            <button
              type="button"
              class="campaign-primary"
              :disabled="busy || campaign.preparationRouteId === ''"
              @click="emit('start-operation')"
            >
              带着口信出发
              <ArrowRight :size="18" aria-hidden="true" />
            </button>
          </div>
        </div>
      </section>

      <section
        v-else-if="showOpening"
        class="campaign-fallback"
      >
        <p class="campaign-kicker">作战桌 · 开场剧情</p>
        <h2>{{ node.title }}</h2>
        <p>{{ node.text }}</p>
        <button type="button" class="campaign-primary" @click="emit('open-story')">
          读第一封便条
          <ArrowRight :size="18" aria-hidden="true" />
        </button>
      </section>

      <section
        v-else-if="campaign.phase === 'operation'"
        class="campaign-operation"
        aria-labelledby="campaign-operation-title"
      >
        <aside class="campaign-battle-map" aria-label="斜向战棋地图">
          <div class="battle-map-head">
            <p class="campaign-kicker">战棋地图 · 第 {{ campaign.day }} 日</p>
            <span class="battle-map-ap">
              {{ campaign.apRemaining }} / {{ campaign.apMax }} AP
            </span>
          </div>
          <div
            class="battle-grid"
            :style="{
              '--grid-columns': '4',
              '--grid-rows': '2',
            }"
          >
            <template v-for="row in routeCells" :key="row[0]!.row">
              <button
                v-for="cell in row"
                :key="`${cell.row}:${cell.column}`"
                type="button"
                class="battle-cell"
                :class="[
                  `battle-cell--${cell.route?.cellType ?? 'empty'}`,
                  {
                    'battle-cell--prep': cell.route?.kind === 'preparation',
                    'battle-cell--goal': cell.route?.kind === 'operation',
                    'battle-cell--active': cell.route?.nodeId === campaign.activeRouteNodeId,
                    'battle-cell--reachable': cell.route !== undefined
                      && cell.route.nodeId !== campaign.activeRouteNodeId
                      && canStepTo(cell.route),
                    'battle-cell--selected': cell.route?.routeId === campaign.operationRouteId,
                  },
                ]"
                :style="{
                  '--grid-row': String(cell.row),
                  '--grid-column': String(cell.column),
                }"
                :disabled="busy
                  || cell.route === undefined
                  || cell.route === activeRoute
                  || !canStepTo(cell.route)"
                :aria-label="cell.route === undefined
                  ? `空格 ${cell.row + 1}-${cell.column + 1}`
                  : `${routeCellKindLabel(cell.route.cellType)} · ${cell.route.label}`"
                @click="cell.route !== undefined ? selectRoute(cell.route.routeId) : undefined"
              >
                <template v-if="cell.route">
                  <span class="battle-cell-icon" aria-hidden="true">
                    <Swords v-if="cell.route.cellType === 'battle'" :size="17" />
                    <Bell v-else-if="cell.route.icon === 'bell'" :size="16" />
                    <Gem v-else-if="cell.route.cellType === 'treasure'" :size="16" />
                    <Sparkles v-else-if="cell.route.cellType === 'supply'" :size="16" />
                    <Flag v-else-if="cell.route.cellType === 'goal'" :size="16" />
                    <BookOpen v-else :size="16" />
                  </span>
                  <span class="battle-cell-cost">{{ cell.route.cost }}</span>
                </template>
                <span v-if="cell.route?.nodeId === campaign.activeRouteNodeId" class="battle-cell-token">
                  旅团
                </span>
                <small v-if="cell.route" class="battle-cell-label">{{ cell.route.label }}</small>
              </button>
            </template>
            <span class="battle-grid-line line-horizontal" aria-hidden="true"></span>
            <span class="battle-grid-line line-vertical" aria-hidden="true"></span>
            <span class="battle-grid-path" aria-hidden="true"></span>
          </div>
          <div class="battle-map-ledger" aria-label="已选路线">
            <p class="campaign-kicker">出发 → 当前格</p>
            <p>
              <span class="ledger-start">
                {{ mapRoutes.find((route) =>
                  route.routeId === campaign.preparationRouteId)?.label
                  ?? '准备走访' }}
              </span>
              <span class="ledger-arrow">→</span>
              <span class="ledger-current">
                {{ activeRoute?.label ?? '尚未推进，先选邻接格' }}
              </span>
            </p>
            <p v-if="campaign.selectedTaskId !== '' && campaign.operationRouteId" class="ledger-selected">
              下一拍锁定：{{ mapRoutes.find(
                (route) => route.routeId === campaign.operationRouteId,
              )?.label }}
            </p>
          </div>
          <p class="battle-map-hint">
            <Map :size="15" aria-hidden="true" />
            {{
              activeRoute === undefined
                ? '选择邻接格推进；队伍停在格内，接触事件后会回来。'
                : `队伍停在「${activeRoute.label}」。选邻接格继续推进。`
            }}
          </p>
        </aside>

        <div class="campaign-formation" aria-labelledby="campaign-formation-title">
          <div class="formation-heading">
            <div>
              <p class="campaign-kicker">伙伴编队 · 两个出战席</p>
              <h2 id="campaign-formation-title">谁站在这一场，决定能说出哪句指令。</h2>
            </div>
            <span class="formation-count">{{ partySeats.length }}/2</span>
          </div>
          <div class="formation-seats" aria-label="当前出战席">
            <button
              v-for="seatIndex in 2"
              :key="seatIndex"
              type="button"
              class="formation-seat"
              :class="{ filled: partySeats[seatIndex - 1] !== undefined }"
              :disabled="busy"
              @click="
                partySeats[seatIndex - 1] !== undefined
                  ? toggleParty(partySeats[seatIndex - 1]!)
                  : undefined
              "
            >
              <CompanionPortrait
                v-if="companionById[partySeats[seatIndex - 1] ?? '']"
                :companion="companionById[partySeats[seatIndex - 1] ?? '']!"
                expression="welcome"
                :reduce-motion="reduceMotion"
              />
              <span v-else class="empty-seat">待命</span>
              <strong>
                {{
                  companionById[partySeats[seatIndex - 1] ?? '']?.name
                    ?? `出战席 ${seatIndex}`
                }}
              </strong>
              <small>
                {{
                  campaign.directives.find((directive) =>
                    directive.companionKey === partySeats[seatIndex - 1])
                    ?.commandText
                    ?? '本场没有已声明指令'
                }}
              </small>
            </button>
          </div>
          <div class="formation-roster" aria-label="伙伴名册">
            <button
              v-for="candidate in rosterCompanions"
              :key="candidate.id"
              type="button"
              :class="{ selected: partySeats.includes(candidate.id) }"
              :aria-pressed="partySeats.includes(candidate.id)"
              :disabled="busy"
              @click="toggleParty(candidate.id)"
            >
              <strong>{{ candidate.name }}</strong>
              <span>
                {{
                  campaign.directives.find((directive) =>
                    directive.companionKey === candidate.id)
                    ?.commandText
                    ?? candidate.epithet
                }}
              </span>
            </button>
          </div>
          <p class="campaign-hint">
            未上场的伙伴不能执行本场指令；换下她会失去对应台词与指令，但主战席仍可继续。
            已排队的指令会在确认接应后锁定。
          </p>
        </div>
        <aside class="campaign-route-map">
          <p class="campaign-kicker">任务地图 · {{ selectedTask?.title ?? '当前委托' }}</p>
          <h2 id="campaign-operation-title">{{ campaign.operationText }}</h2>
          <p class="campaign-route-source">{{ selectedTask?.sourceText }}</p>
          <p class="campaign-route-translation">{{ selectedTask?.sourceTranslation }}</p>
          <div class="route-timeline" aria-label="路线与拍点">
            <span class="timeline-node active">码头</span>
            <span class="timeline-line"></span>
            <span class="timeline-node">外堤</span>
            <span class="timeline-line"></span>
            <span class="timeline-node">遭遇</span>
            <span class="timeline-line"></span>
            <span class="timeline-node">据点</span>
          </div>
          <div class="campaign-world-signal">
            <Map :size="16" aria-hidden="true" />
            <span>{{ campaign.briefing }}</span>
          </div>
        </aside>

        <div class="campaign-command-seats">
          <p class="campaign-kicker">当前格事件 · 接触后进入原剧情/战斗</p>
          <div v-if="campaign.selectedTaskId !== '' && campaign.operations.length > 0" class="route-branch">
            <button
              v-for="route in campaign.operations"
              :key="route.routeId"
              type="button"
              class="branch-card"
              :class="[
                routeCostClass(route),
                { 'route-selected': campaign.operationRouteId === route.routeId },
              ]"
              :disabled="busy || routeAvailability(route, campaign.apRemaining).disabled"
              @click="selectRoute(route.routeId)"
            >
              <span class="branch-icon">{{ route.cost }} AP</span>
              <strong>{{ route.label }} · {{ routeCellKindLabel(route.cellType) }}</strong>
              <span>{{ route.hint }}</span>
              <small>{{ route.sourceText }}</small>
              <small>格 R{{ route.row + 1 }} · C{{ route.column + 1 }}</small>
            </button>
          </div>

          <div class="directive-header">
            <div>
              <p class="campaign-kicker">共享 AP 指令席</p>
              <h2>先说哪一句，再决定何时执行</h2>
            </div>
            <span class="campaign-ap-large">
              <span
                v-for="index in campaign.apMax"
                :key="index"
                class="ap-bead"
                :class="{ spent: index > campaign.apRemaining }"
              ></span>
              {{ campaign.apRemaining }} AP
            </span>
          </div>
          <div class="directive-grid" :aria-label="`${campaign.directives.length} 位伙伴指令`">
            <article
              v-for="directive in campaign.directives"
              :key="directive.directiveId"
              class="directive-card"
              :class="{ queued: campaignCanQueue(campaign, directive.directiveId) }"
            >
              <div class="directive-companion">
                <span class="seat-icon">
                  <Users :size="17" aria-hidden="true" />
                </span>
                <strong>{{ companionName(directive.companionKey) }}</strong>
                <span>{{ directive.apLabel }}</span>
              </div>
              <p class="directive-command">{{ directive.commandText }}</p>
              <p class="directive-mean">{{ directive.commandMeaning }}</p>
              <p class="directive-evidence">
                <Shield :size="15" aria-hidden="true" />
                依据：{{ directive.evidence }}
              </p>
              <div class="directive-options">
                <button
                  v-for="preview in directivePreviews(directive)"
                  :key="preview.timing"
                  type="button"
                  class="timing-button"
                  :class="{
                    urgent: preview.timing === 'before',
                    settled: preview.timing === 'after',
                    held: preview.timing === 'until',
                  }"
                  :disabled="busy || !campaignCanQueue(campaign, directive.directiveId)"
                  @click="queue(directive, preview.timing)"
                >
                  <strong>{{ preview.timing }}</strong>
                  <span>{{ preview.result }}</span>
                </button>
              </div>
            </article>
          </div>
          <div v-if="campaign.orders.length > 0" class="order-queue" aria-label="排队指令">
            <p class="campaign-kicker">已排队 · 先发生的拍点在前</p>
            <div
              v-for="order in campaign.orders"
              :key="order.directiveId"
              class="order-row"
            >
              <span class="order-turn">{{ order.status === 'resolved' ? '已执行' : '待执行' }}</span>
              <strong>{{ companionName(
                campaign.directives.find((d) => d.directiveId === order.directiveId)?.companionKey ?? '',
              ) }}</strong>
              <span class="order-timing">{{ order.timing }}</span>
              <span>{{ order.resultText }}</span>
              <small>{{ order.cost }} AP</small>
            </div>
          </div>
          <div class="campaign-actions">
            <button
              type="button"
              class="campaign-primary"
              :disabled="busy || readyOrders.length === 0 || campaign.operationRouteId === ''"
              @click="emit('enter-steady')"
            >
              确认路线与指令，进入接应
              <ArrowRight :size="18" aria-hidden="true" />
            </button>
            <button
              type="button"
              class="campaign-secondary"
              :disabled="busy"
              @click="emit('open-story')"
            >
              重读原句与剧情
            </button>
          </div>
          <p
            v-if="readyOrders.length === 0"
            class="campaign-hint"
          >
            请先选择一条伙伴指令与时机。未排队的口信不会替玩家扣 AP。
          </p>
        </div>
      </section>

      <section
        v-else-if="campaign.phase === 'stronghold'"
        class="campaign-stronghold"
        aria-labelledby="campaign-stronghold-title"
      >
        <div class="inn-silhouette" aria-hidden="true">
          <span class="inn-window"></span>
          <span class="inn-lamp"></span>
          <span class="inn-chimney"></span>
        </div>
        <div class="stronghold-copy">
          <p class="campaign-kicker">据点 · {{ campaign.journalPlace }}</p>
          <h2 id="campaign-stronghold-title">今晚只选一次真正改变明日的行动。</h2>
          <p>{{ campaign.strongholdText }}</p>
          <div v-if="activeCompanions.length > 0" class="stronghold-party">
            <div
              v-for="companion in activeCompanions"
              :key="companion.id"
              class="stronghold-member"
            >
              <CompanionPortrait
                :companion="companion"
                :expression="companion.id === props.run.companionKey ? 'welcome' : 'relief'"
                :costume-id="companion.defaultCostumeId ?? 'summer-travel'"
                :reduce-motion="reduceMotion"
              />
              <span>{{ companion.name }}</span>
            </div>
          </div>
          <p class="campaign-hint">
            读到的新句、角色表情和路线标记都会被记录；回看不触发第二次奖励。
          </p>
          <div class="campaign-actions">
            <button
              type="button"
              class="campaign-primary"
              :disabled="busy"
              @click="emit('open-story')"
            >
              拜访一位伙伴
              <ArrowRight :size="18" aria-hidden="true" />
            </button>
            <button
              type="button"
              class="campaign-secondary"
              :disabled="busy"
              @click="emit('classic-study')"
            >
              去做经典闪卡
            </button>
            <button
              type="button"
              class="campaign-secondary"
              :disabled="busy || !canFinishDay"
              @click="finishDay"
            >
              收好笔记，结算战报
              <Clock3 :size="18" aria-hidden="true" />
            </button>
          </div>
        </div>
      </section>

      <section
        v-else-if="campaign.phase === 'report' || campaign.phase === 'epilogue' || campaign.phase === 'completed'"
        class="campaign-report"
        aria-labelledby="campaign-report-title"
      >
        <div v-if="report" class="report-sheet" :class="{ missed: reportHasMissed(report) }">
          <div class="report-header">
            <span class="report-seal">港务</span>
            <div>
              <p class="campaign-kicker">自动战报 · 第 {{ report.day }} 日</p>
              <h2 id="campaign-report-title">{{ campaign.dayTitle }}</h2>
            </div>
            <span class="report-noise" aria-hidden="true"></span>
          </div>
          <p class="report-source">{{ report.sourceText }}</p>
          <p class="report-translation">{{ report.sourceTranslation }}</p>
          <div class="report-columns">
            <div>
              <p class="campaign-kicker">实际发生</p>
              <ul>
                <li v-for="effect in report.effects" :key="effect">{{ effect }}</li>
              </ul>
              <p class="campaign-kicker">放弃与失去</p>
              <ul>
                <li v-for="missed in report.missed" :key="missed">{{ missed }}</li>
              </ul>
            </div>
            <div class="report-letter">
              <p class="campaign-kicker">港务站回信</p>
              <p v-if="report.sourceText">{{ report.sourceText }}</p>
              <p v-if="report.sourceTranslation" class="report-letter-translation">
                {{ report.sourceTranslation }}
              </p>
              <p v-if="campaign.letterText">{{ campaign.letterText }}</p>
              <p v-if="campaign.letterTranslation" class="report-letter-translation">
                {{ campaign.letterTranslation }}
              </p>
              <p class="campaign-hint">{{ report.nextDayPreview }}</p>
            </div>
          </div>
          <div class="report-rows">
            <span>{{ campaign.preparationRouteId }} → {{ campaign.operationRouteId }}</span>
            <span>{{ campaign.incidence }}</span>
            <span>{{ campaign.orders.length }} 条指令</span>
          </div>
        </div>
        <div class="campaign-report-actions">
          <button
            type="button"
            class="campaign-primary"
            :disabled="busy"
            @click="campaign.phase === 'report' ? emit('next-day') : emit('open-epilogue')"
          >
            {{ campaign.phase === 'report' ? '进入下一日准备' : '查看结局回信' }}
            <ArrowRight :size="18" aria-hidden="true" />
          </button>
          <button
            type="button"
            class="campaign-secondary"
            :disabled="busy"
            @click="emit('open-story')"
          >
            回看剧情原文
          </button>
        </div>
        <div v-if="campaign.phase === 'epilogue' || campaign.phase === 'completed'" class="ending-strip">
          <Flame :size="22" aria-hidden="true" />
          <div>
            <p class="campaign-kicker">结局 · {{ campaign.endingTitle }}</p>
            <p>{{ report?.effects.join(' ') }}</p>
          </div>
          <button type="button" class="campaign-primary" @click="emit('open-report')">
            回到战报
          </button>
        </div>
      </section>
    </template>

    <footer class="campaign-footer">
      <span>
        <Shield :size="15" aria-hidden="true" />
        服务端检查点 · run v{{ run.runVersion }}
      </span>
      <span v-if="campaign.rulesVersion === 'legacy'">
        <ArrowLeftRight :size="15" aria-hidden="true" />
        旧档固定内容
      </span>
      <span v-else>
        <ArrowLeftRight :size="15" aria-hidden="true" />
        固定内容 v{{ run.contentVersion }}
      </span>
      <span>
        <Send :size="15" aria-hidden="true" />
        {{ step.label }} · {{ step.detail }}
      </span>
    </footer>
  </section>
</template>

<style scoped>
.campaign-stage {
  --ink: #f4e6ce;
  --muted: #c8b390;
  --gold: #d8b87a;
  --gold-bright: #f2d79b;
  --paper: #ead9b7;
  --paper-deep: #c4a776;
  --night: #101820;
  --sea: #263e47;
  display: flex;
  min-height: 720px;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid rgb(220 187 121 / 28%);
  border-radius: 8px;
  background:
    radial-gradient(circle at 80% -10%, rgb(246 210 142 / 14%), transparent 40%),
    linear-gradient(150deg, #0f171e, #1d2426 44%, #11171b);
  box-shadow:
    inset 0 0 90px rgb(0 0 0 / 42%),
    0 22px 60px rgb(0 0 0 / 30%);
  color: var(--ink);
  font-family: "Songti SC", "Noto Serif CJK SC", Georgia, serif;
  isolation: isolate;
}

.campaign-ribbon {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto auto;
  align-items: center;
  gap: 16px;
  border-bottom: 1px solid rgb(219 185 120 / 24%);
  padding: 13px clamp(18px, 3vw, 34px);
  background: rgb(9 14 18 / 72%);
  backdrop-filter: blur(8px);
}

.campaign-backwards,
.campaign-back {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: 0;
  border-right: 1px solid rgb(219 185 120 / 20%);
  padding: 6px 14px 6px 0;
  background: transparent;
  color: var(--muted);
  cursor: pointer;
  font: inherit;
  font-size: 0.78rem;
}

.campaign-heading {
  display: flex;
  min-width: 0;
  align-items: baseline;
  gap: 12px;
}

.campaign-day {
  color: var(--gold);
  font-size: 0.72rem;
  letter-spacing: 0.15em;
  white-space: nowrap;
}

.campaign-heading strong {
  overflow: hidden;
  color: var(--ink);
  font-size: clamp(0.95rem, 2vw, 1.2rem);
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.campaign-phases {
  display: flex;
  align-items: center;
  gap: 2px;
}

.campaign-phase {
  position: relative;
  padding: 5px 9px;
  color: rgb(200 179 144 / 48%);
  font-size: 0.72rem;
  letter-spacing: 0.08em;
}

.campaign-phase.done {
  color: rgb(216 184 122 / 72%);
}

.campaign-phase.active {
  color: var(--gold-bright);
}

.campaign-phase.active::after {
  position: absolute;
  right: 8px;
  bottom: 0;
  left: 8px;
  height: 2px;
  background: var(--gold);
  content: "";
}

.campaign-ap,
.campaign-ap-large {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--gold);
  font-size: 0.76rem;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.campaign-ap-large {
  font-size: 0.9rem;
}

.ap-bead {
  width: 9px;
  height: 9px;
  border: 1px solid rgb(232 201 139 / 60%);
  border-radius: 50%;
  background: radial-gradient(circle, rgb(255 224 166 / 92%), rgb(192 145 64 / 28));
  box-shadow: 0 0 7px rgb(231 189 103 / 32%);
}

.ap-bead.spent {
  border-color: rgb(196 167 112 / 24%);
  background: transparent;
  box-shadow: none;
}

.campaign-table {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(340px, 0.85fr);
  min-height: 0;
  flex: 1;
}

.campaign-map {
  position: relative;
  display: flex;
  min-height: 570px;
  flex-direction: column;
  justify-content: flex-end;
  overflow: hidden;
  padding: clamp(24px, 5vw, 70px);
  background:
    radial-gradient(ellipse at 66% 46%, rgb(95 137 139 / 18%), transparent 35%),
    radial-gradient(ellipse at 18% 72%, rgb(190 142 74 / 14%), transparent 28%),
    linear-gradient(160deg, #243a3d 0 32%, #102229 62%, #0b1419);
}

.campaign-map::before {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(116deg, transparent 40%, rgb(210 176 105 / 10%) 40.2% 41%, transparent 41.2%),
    linear-gradient(133deg, transparent 53%, rgb(210 176 105 / 8%) 53.2% 54%, transparent 54.2%);
  content: "";
  pointer-events: none;
}

.map-noise {
  position: absolute;
  inset: 0;
  background-image:
    radial-gradient(circle at 18% 26%, rgb(255 225 164 / 40%) 0 1px, transparent 1.2px),
    radial-gradient(circle at 72% 36%, rgb(255 225 164 / 26%) 0 1.2px, transparent 1.4px),
    radial-gradient(circle at 52% 65%, rgb(255 225 164 / 26%) 0 1.1px, transparent 1.4px);
  background-size: 120px 120px, 180px 180px, 220px 220px;
  opacity: 0.35;
  pointer-events: none;
}

.region-marker {
  position: absolute;
  display: flex;
  align-items: center;
  flex-direction: column;
  color: rgb(244 229 203 / 68%);
}

.region-marker span {
  border: 1px solid rgb(221 186 117 / 42%);
  border-radius: 50%;
  padding: 5px 9px;
  background: rgb(11 18 22 / 72%);
  font-size: 0.68rem;
  letter-spacing: 0.12em;
}

.region-marker strong {
  max-width: 130px;
  margin-top: 7px;
  color: var(--gold);
  font-size: 0.72rem;
  font-weight: 500;
  text-align: center;
}

.marker-tide {
  top: 19%;
  left: 22%;
}

.marker-mail {
  top: 33%;
  right: 21%;
}

.marker-light {
  right: 28%;
  bottom: 29%;
}

.map-route {
  position: absolute;
  border-top: 1px dashed rgb(218 184 117 / 28%);
  pointer-events: none;
  transform-origin: left center;
}

.route-dashed {
  top: 31%;
  left: 26%;
  width: 48%;
  transform: rotate(9deg);
}

.route-lit {
  right: 29%;
  bottom: 33%;
  width: 24%;
  border-top-color: rgb(235 196 118 / 50%);
  transform: rotate(-24deg);
}

.campaign-briefing {
  position: relative;
  z-index: 1;
  max-width: 38rem;
}

.campaign-kicker {
  margin: 0 0 9px;
  color: var(--gold);
  font-size: 0.7rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.campaign-briefing h1 {
  margin: 0 0 14px;
  color: #fff1d5;
  font-size: clamp(2.2rem, 5vw, 4.6rem);
  font-weight: 500;
  line-height: 1.08;
  letter-spacing: 0.04em;
  text-shadow: 0 12px 40px rgb(0 0 0 / 70%);
}

.campaign-briefing p {
  max-width: 34rem;
  border-left: 2px solid rgb(213 178 107 / 45%);
  padding-left: 14px;
  color: rgb(244 230 206 / 78%);
  font-size: 0.92rem;
  line-height: 1.8;
}

.campaign-map-legend {
  display: flex;
  gap: 20px;
  margin-top: 34px;
  color: rgb(220 201 166 / 48%);
  font-size: 0.68rem;
}

.legend-dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 5px;
  border-radius: 50%;
  background: var(--gold);
}

.legend-dot.dim {
  background: rgb(180 160 128 / 35%);
}

.legend-shape {
  color: var(--gold);
  font-style: normal;
}

.campaign-territory {
  overflow-y: auto;
  border-left: 1px solid rgb(220 186 121 / 20%);
  padding: clamp(22px, 4vw, 46px);
  background:
    linear-gradient(180deg, rgb(16 24 27 / 84%), rgb(22 29 28 / 74%));
}

.task-ticket {
  position: relative;
  display: flex;
  flex-direction: column;
  border: 1px solid rgb(216 184 122 / 24%);
  border-radius: 3px;
  margin-bottom: 16px;
  padding: 17px 18px 18px;
  background:
    linear-gradient(90deg, rgb(239 220 184 / 10%), rgb(239 220 184 / 4%));
  transition: border-color 160ms ease, background 160ms ease;
}

.task-ticket.selected {
  border-color: rgb(242 215 155 / 70%);
  background:
    linear-gradient(90deg, rgb(239 215 166 / 20%), rgb(239 215 166 / 6%));
}

.task-ticket.unavailable {
  opacity: 0.56;
}

.task-stamp {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  color: var(--muted);
  font-size: 0.7rem;
}

.task-stamp strong {
  color: var(--gold);
  font-weight: 500;
}

.task-copy h2 {
  margin: 0 0 9px;
  color: #f6e9d2;
  font-size: 1.15rem;
  font-weight: 600;
  line-height: 1.35;
}

.task-copy > p {
  margin: 0 0 9px;
  color: rgb(216 199 168 / 74%);
  font-size: 0.82rem;
  line-height: 1.7;
}

.task-source {
  color: var(--gold-bright) !important;
  font-family: "Iowan Old Style", Georgia, serif;
  font-size: 0.88rem !important;
  letter-spacing: 0.02em;
}

.task-translation {
  color: rgb(217 199 165 / 55%) !important;
  font-style: italic;
}

.task-copy dl {
  display: grid;
  gap: 5px;
  margin: 12px 0;
}

.task-copy dl div {
  display: grid;
  grid-template-columns: 6.3em minmax(0, 1fr);
  gap: 9px;
  font-size: 0.75rem;
  line-height: 1.5;
}

.task-copy dt {
  color: rgb(209 190 157 / 52%);
}

.task-copy dd {
  margin: 0;
  color: rgb(239 219 185 / 78%);
}

.task-signal {
  display: flex;
  align-items: baseline;
  gap: 6px;
  border-top: 1px solid rgb(216 184 122 / 16%);
  padding-top: 11px;
  color: rgb(220 192 138 / 64%) !important;
  font-size: 0.72rem !important;
}

.campaign-primary,
.campaign-secondary,
.route-card,
.branch-card {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: 1px solid rgb(234 201 140 / 40%);
  border-radius: 3px;
  padding: 11px 14px;
  background: linear-gradient(180deg, rgb(71 57 37 / 74%), rgb(35 29 25 / 78%));
  color: #f6e4c2;
  cursor: pointer;
  font: inherit;
  font-size: 0.82rem;
  letter-spacing: 0.01em;
  transition:
    border-color 140ms ease,
    background 140ms ease,
    color 140ms ease;
}

.campaign-primary {
  border-color: rgb(244 213 148 / 58%);
  padding: 12px 18px;
  background: linear-gradient(180deg, #675132, #342b25);
  color: #fff0d2;
}

.campaign-secondary {
  border-color: rgb(218 191 140 / 22%);
  background: transparent;
  color: rgb(239 216 176 / 64%);
}

.campaign-primary:hover:not(:disabled),
.campaign-secondary:hover:not(:disabled),
.route-card:hover:not(:disabled),
.branch-card:hover:not(:disabled) {
  border-color: rgb(249 222 160 / 82%);
  background: linear-gradient(180deg, #7b613a, #403228);
}

.campaign-primary:disabled,
.campaign-secondary:disabled,
.route-card:disabled,
.branch-card:disabled {
  cursor: not-allowed;
  opacity: 0.45;
}

.task-ticket .campaign-primary {
  align-self: flex-end;
  margin-top: 10px;
}

.campaign-subpanel {
  border-top: 1px solid rgb(216 184 122 / 16%);
  margin-top: 24px;
  padding-top: 22px;
}

.campaign-subcopy {
  margin: 0 0 14px;
  color: rgb(218 199 165 / 68%);
  font-size: 0.78rem;
  line-height: 1.6;
}

.route-column {
  display: grid;
  gap: 9px;
  margin-bottom: 13px;
}

.route-card,
.branch-card {
  align-items: flex-start;
  flex-direction: column;
  justify-content: flex-start;
  gap: 5px;
  text-align: left;
  background: rgb(17 24 27 / 56%);
}

.route-selected {
  border-color: rgb(244 213 148 / 78%);
  background: rgb(76 60 36 / 66%);
}

.route-unavailable {
  border-style: dashed;
  opacity: 0.55;
}

.route-icon {
  display: inline-flex;
  align-items: center;
  color: var(--gold);
}

.route-card strong,
.branch-card strong {
  color: #f1e1c4;
  font-size: 0.85rem;
  font-weight: 500;
}

.route-card span:not(.route-icon),
.branch-card span:not(.branch-icon) {
  color: rgb(213 195 165 / 64%);
  font-size: 0.74rem;
  line-height: 1.5;
}

.route-card small,
.branch-card small {
  color: rgb(214 186 132 / 56%);
  font-size: 0.7rem;
}

.campaign-operation {
  display: grid;
  min-height: 640px;
  grid-template-columns: minmax(0, 1.15fr) minmax(300px, 0.85fr);
  grid-template-rows: auto auto 1fr;
  column-gap: 0;
  flex: 1;
}

.campaign-grid-mode {
  max-height: calc(100vh - 120px);
  overflow: auto;
}

.campaign-grid-mode .campaign-operation {
  min-height: 0;
}

.campaign-grid-mode .campaign-battle-map {
  min-height: 430px;
}

.campaign-grid-mode .campaign-command-seats {
  max-height: 52vh;
}

.campaign-battle-map {
  position: relative;
  grid-column: 1;
  grid-row: 1 / 3;
  padding: clamp(20px, 3vw, 34px) clamp(22px, 4vw, 44px);
  background:
    radial-gradient(ellipse at 50% 35%, rgb(92 142 132 / 22%), transparent 55%),
    linear-gradient(160deg, #1c3434, #0f1d1f 72%);
  overflow: hidden;
}

.campaign-battle-map::before {
  position: absolute;
  inset: 0;
  background-image:
    radial-gradient(circle at 22% 30%, rgb(243 211 143 / 42%) 0 1px, transparent 1.4px),
    radial-gradient(circle at 68% 62%, rgb(243 211 143 / 28%) 0 1.1px, transparent 1.5px);
  background-size: 130px 130px, 180px 180px;
  content: "";
  opacity: 0.4;
  pointer-events: none;
}

.battle-map-head {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 12px;
}

.battle-map-ap {
  color: var(--gold-bright);
  font-size: 0.8rem;
  font-variant-numeric: tabular-nums;
}

.battle-grid {
  --cell-w: 104px;
  --cell-h: 62px;
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(var(--grid-columns), var(--cell-w));
  grid-template-rows: repeat(var(--grid-rows), var(--cell-h));
  width: min-content;
  margin: 0 auto;
  padding: 16px 20px;
  transform: rotate(-12deg) skewX(12deg);
  transform-origin: center;
}

.battle-cell {
  position: relative;
  grid-row: calc(var(--grid-row) + 1);
  grid-column: calc(var(--grid-column) + 1);
  margin: 3px;
  border: 1px solid rgb(215 186 124 / 26%);
  border-radius: 3px;
  padding: 5px 6px;
  background:
    linear-gradient(145deg, rgb(36 58 60 / 92%), rgb(19 34 38 / 92%));
  color: rgb(235 220 191 / 58%);
  cursor: default;
  transform: skewX(-12deg);
  transition:
    border-color 160ms ease,
    box-shadow 160ms ease,
    background-color 160ms ease,
    transform 160ms ease;
}

.battle-cell:not(:disabled) {
  cursor: pointer;
}

.battle-cell--goal {
  border-color: rgb(213 177 103 / 56%);
  background:
    radial-gradient(circle at 72% 18%, rgb(240 202 122 / 16%), transparent 58%),
    linear-gradient(145deg, rgb(49 70 66 / 94%), rgb(25 43 44 / 94%));
}

.battle-cell--battle {
  border-style: double;
  border-color: rgb(206 160 104 / 60%);
}

.battle-cell--active {
  background:
    radial-gradient(circle at 50% 40%, rgb(255 218 141 / 32%), transparent 60%),
    linear-gradient(145deg, #4c5b41, #163331);
  box-shadow:
    inset 0 0 0 1px rgb(255 225 167 / 50%),
    0 8px 22px rgb(0 0 0 / 38%);
  color: #fff0d1;
}

.battle-cell--reachable {
  border-color: rgb(232 195 126 / 80%);
}

.battle-cell--reachable:hover {
  background:
    radial-gradient(circle at 50% 30%, rgb(255 221 153 / 24%), transparent 64%),
    linear-gradient(145deg, #40544b, #173330);
  transform: skewX(-12deg) translateY(-2px);
}

.battle-cell--selected {
  box-shadow:
    inset 0 0 0 2px rgb(112 190 157 / 62%),
    0 0 18px rgb(112 190 157 / 28%);
}

.battle-cell--empty {
  border-color: rgb(215 186 124 / 9%);
  background: rgb(16 27 30 / 46%);
}

.battle-cell-icon {
  display: flex;
  align-items: center;
  color: var(--gold);
}

.battle-cell--battle .battle-cell-icon {
  color: #e9a068;
}

.battle-cell--supply .battle-cell-icon {
  color: #87c0a6;
}

.battle-cell--treasure .battle-cell-icon {
  color: #f0cf8d;
}

.battle-cell-cost {
  position: absolute;
  top: 4px;
  right: 6px;
  color: rgb(243 214 152 / 76%);
  font-size: 0.62rem;
}

.battle-cell-token {
  position: absolute;
  bottom: -8px;
  left: 8px;
  border: 1px solid rgb(245 211 143 / 70%);
  border-radius: 99px;
  padding: 1px 6px;
  background: #1b2d2b;
  color: #f8e1b4;
  font-size: 0.62rem;
  white-space: nowrap;
}

.battle-cell-label {
  display: block;
  overflow: hidden;
  margin-top: 5px;
  color: rgb(236 218 182 / 68%);
  font-size: 0.64rem;
  line-height: 1.3;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.battle-cell--active .battle-cell-label {
  color: #fff0d5;
}

.battle-grid-line {
  position: absolute;
  border-color: rgb(215 185 121 / 18%);
  pointer-events: none;
}

.line-horizontal {
  top: 50%;
  right: -4%;
  left: -4%;
  border-top: 1px dashed rgb(215 185 121 / 30%);
}

.line-vertical {
  top: -6%;
  bottom: -6%;
  left: 50%;
  border-left: 1px dashed rgb(215 185 121 / 24%);
}

.battle-grid-path {
  position: absolute;
  top: 33%;
  right: 30%;
  width: 32%;
  border-top: 2px solid rgb(236 200 126 / 38%);
  transform: rotate(-24deg);
  pointer-events: none;
}

.battle-map-hint {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 7px;
  margin: 4px 0 20px;
  color: rgb(226 205 170 / 62%);
  font-size: 0.76rem;
  line-height: 1.6;
}

.battle-map-ledger {
  position: relative;
  z-index: 1;
  margin-bottom: 10px;
  border-left: 2px solid rgb(219 184 117 / 40%);
  padding-left: 12px;
  color: rgb(232 212 176 / 70%);
  font-size: 0.78rem;
}

.battle-map-ledger p {
  margin: 3px 0;
}

.ledger-arrow {
  padding: 0 8px;
  color: var(--gold);
}

.ledger-current,
.ledger-selected {
  color: var(--gold-bright);
}

.campaign-route-map {
  position: relative;
  grid-column: 2;
  grid-row: 1;
  overflow: hidden;
  border-left: 1px solid rgb(220 186 121 / 18%);
  padding: clamp(24px, 4vw, 46px) clamp(22px, 3vw, 38px);
  background:
    radial-gradient(ellipse at 16% 34%, rgb(64 104 108 / 36%), transparent 45%),
    linear-gradient(160deg, #182b2d, #111d20 68%);
}

.campaign-route-map::before {
  position: absolute;
  inset: 0;
  background:
    repeating-linear-gradient(
      10deg,
      transparent 0 34px,
      rgb(216 184 122 / 6%) 35px 36px,
      transparent 37px 68px
    );
  content: "";
  opacity: 0.6;
  pointer-events: none;
}

.campaign-route-map h2 {
  position: relative;
  z-index: 1;
  margin: 0 0 22px;
  color: #f5e7ce;
  font-size: clamp(1.6rem, 3vw, 2.5rem);
  font-weight: 500;
  line-height: 1.25;
}

.campaign-route-source,
.campaign-route-translation {
  position: relative;
  z-index: 1;
  margin: 0 0 9px;
  color: var(--gold-bright);
  font-size: 0.86rem;
  line-height: 1.6;
}

.campaign-route-translation {
  color: rgb(215 194 160 / 64%);
  font-size: 0.76rem;
  font-style: italic;
}

.route-timeline {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 5px;
  margin: 34px 0;
}

.timeline-node {
  border: 1px solid rgb(219 184 117 / 34%);
  border-radius: 50%;
  padding: 5px 8px;
  color: rgb(238 216 180 / 68%);
  font-size: 0.65rem;
  white-space: nowrap;
}

.timeline-node.active {
  border-color: var(--gold);
  color: var(--gold-bright);
}

.timeline-line {
  height: 1px;
  flex: 1;
  background: rgb(219 184 117 / 30%);
}

.campaign-world-signal {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: flex-start;
  gap: 8px;
  border: 1px solid rgb(219 184 117 / 20%);
  padding: 12px;
  color: rgb(232 211 174 / 66%);
  font-size: 0.78rem;
  line-height: 1.65;
}

.campaign-command-seats {
  grid-column: 1 / 3;
  grid-row: 2;
  overflow-y: auto;
  border-top: 1px solid rgb(220 186 121 / 18%);
  padding: clamp(22px, 4vw, 46px);
}

.route-branch {
  display: grid;
  gap: 10px;
  margin-bottom: 28px;
}

.branch-card {
  border-left: 3px solid rgb(219 184 117 / 38%);
  padding: 14px;
}

.branch-icon {
  color: var(--gold) !important;
  font-size: 0.76rem !important;
  font-variant-numeric: tabular-nums;
}

.directive-header {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 16px;
  border-bottom: 1px solid rgb(219 184 117 / 22%);
  margin-bottom: 16px;
  padding-bottom: 13px;
}

.directive-header h2 {
  margin: 0;
  color: #f4e6ce;
  font-size: clamp(1.2rem, 2.4vw, 1.7rem);
  font-weight: 500;
  line-height: 1.3;
}

.directive-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 13px;
}

.directive-card {
  position: relative;
  display: flex;
  flex-direction: column;
  border: 1px solid rgb(219 184 117 / 24%);
  border-radius: 3px;
  padding: 15px;
  background:
    linear-gradient(160deg, rgb(77 63 44 / 34%), rgb(19 26 27 / 62%));
}

.directive-card.queued {
  border-color: rgb(219 184 117 / 42%);
}

.directive-companion {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 11px;
  color: rgb(242 221 185 / 80%);
  font-size: 0.76rem;
}

.seat-icon {
  display: inline-flex;
  align-items: center;
  color: var(--gold);
}

.directive-companion strong {
  font-weight: 500;
}

.directive-companion span:last-child {
  margin-left: auto;
  color: var(--gold);
  font-size: 0.7rem;
}

.directive-command {
  margin: 0 0 8px;
  color: var(--gold-bright);
  font-family: "Iowan Old Style", Georgia, serif;
  font-size: 0.98rem;
  line-height: 1.45;
}

.directive-mean {
  margin: 0 0 12px;
  color: rgb(216 198 168 / 62%);
  font-size: 0.74rem;
  line-height: 1.5;
}

.directive-evidence {
  display: flex;
  gap: 6px;
  border-top: 1px solid rgb(219 184 117 / 14%);
  margin: 0 0 12px;
  padding-top: 9px;
  color: rgb(213 186 133 / 58%);
  font-size: 0.7rem;
  line-height: 1.5;
}

.directive-options {
  display: grid;
  gap: 6px;
}

.timing-button {
  display: flex;
  min-height: 50px;
  align-items: center;
  gap: 8px;
  border: 1px solid rgb(219 184 117 / 22%);
  padding: 8px;
  background: rgb(8 13 16 / 38%);
  color: rgb(232 211 174 / 70%);
  cursor: pointer;
  font: inherit;
  font-size: 0.7rem;
  text-align: left;
}

.timing-button strong {
  min-width: 4.4em;
  color: var(--gold);
  font-family: "Iowan Old Style", Georgia, serif;
  font-size: 0.82rem;
  font-weight: 500;
}

.timing-button:hover:not(:disabled) {
  border-color: rgb(244 213 148 / 66%);
  background: rgb(84 65 38 / 44%);
}

.timing-button.urgent {
  border-left: 2px solid #c27666;
}

.timing-button.settled {
  border-left: 2px solid #a8c7b6;
}

.timing-button.held {
  border-left: 2px solid #d0a85e;
}

.order-queue {
  border-top: 1px solid rgb(219 184 117 / 18%);
  margin-top: 22px;
  padding-top: 17px;
}

.order-row {
  display: flex;
  align-items: baseline;
  gap: 11px;
  padding: 9px 0;
  border-bottom: 1px solid rgb(219 184 117 / 12%);
  color: rgb(226 204 169 / 68%);
  font-size: 0.76rem;
}

.order-turn {
  min-width: 3.6em;
  color: var(--gold);
  font-size: 0.68rem;
}

.order-row strong {
  font-weight: 500;
}

.order-timing {
  color: var(--gold-bright);
  font-family: "Iowan Old Style", Georgia, serif;
}

.order-row small {
  margin-left: auto;
  color: rgb(216 191 147 / 52%);
}

.campaign-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
  margin-top: 22px;
}

.campaign-stronghold {
  position: relative;
  display: grid;
  min-height: 600px;
  grid-template-columns: minmax(270px, 0.7fr) minmax(340px, 1.3fr);
  flex: 1;
  overflow: hidden;
  background:
    radial-gradient(ellipse at 18% 50%, rgb(204 145 74 / 22%), transparent 42%),
    linear-gradient(160deg, #221b1a, #17181b 72%);
}

.inn-silhouette {
  position: relative;
  overflow: hidden;
  border-right: 1px solid rgb(219 184 117 / 18%);
}

.inn-window {
  position: absolute;
  top: 19%;
  left: 22%;
  width: 40%;
  height: 34%;
  border: 1px solid rgb(219 184 117 / 26%);
  background:
    linear-gradient(90deg, transparent 48%, rgb(219 184 117 / 18%) 49% 51%, transparent 52%),
    linear-gradient(180deg, rgb(255 198 106 / 20%), rgb(73 51 29 / 16%));
  box-shadow:
    0 0 80px rgb(255 190 101 / 15%),
    inset 0 0 50px rgb(255 192 100 / 8%);
}

.inn-lamp {
  position: absolute;
  top: 13%;
  right: 19%;
  width: 10%;
  aspect-ratio: 1;
  border-radius: 50%;
  background: radial-gradient(circle, rgb(255 218 141 / 68%), rgb(230 157 70 / 18%) 45%, transparent 70%);
  filter: blur(2px);
}

.inn-chimney {
  position: absolute;
  bottom: 7%;
  left: 12%;
  width: 76%;
  height: 28%;
  background:
    linear-gradient(90deg, rgb(82 49 32 / 66%), rgb(54 35 28 / 52%));
  clip-path: polygon(0 100%, 9% 23%, 56% 2%, 100% 33%, 100% 100%);
  opacity: 0.8;
}

.stronghold-copy {
  align-self: center;
  padding: clamp(24px, 5vw, 62px);
}

.stronghold-copy h2 {
  max-width: 28rem;
  margin: 0 0 17px;
  color: #f6e8cf;
  font-size: clamp(1.6rem, 3vw, 2.45rem);
  font-weight: 500;
  line-height: 1.35;
}

.stronghold-copy > p {
  max-width: 35rem;
  color: rgb(226 207 177 / 68%);
  font-size: 0.86rem;
  line-height: 1.8;
}

.stronghold-party {
  display: flex;
  align-items: end;
  gap: 8px;
  margin: 22px 0;
}

.stronghold-member {
  position: relative;
  display: flex;
  min-width: 0;
  flex-direction: column;
  align-items: center;
}

.stronghold-member :deep(.companion-portrait) {
  max-height: 210px;
}

.stronghold-member span {
  margin-top: -4px;
  border: 1px solid rgb(219 184 117 / 22%);
  padding: 3px 8px;
  background: rgb(18 17 17 / 72%);
  color: rgb(236 215 180 / 72%);
  font-size: 0.68rem;
}

.campaign-hint {
  color: rgb(207 187 155 / 50%);
  font-size: 0.72rem;
  line-height: 1.6;
}

.campaign-report {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 15px;
  padding: clamp(20px, 4vw, 44px);
}

.report-sheet {
  position: relative;
  flex: 1;
  overflow: hidden;
  border: 1px solid rgb(219 184 117 / 36%);
  border-radius: 2px;
  padding: clamp(20px, 3vw, 38px);
  background:
    linear-gradient(180deg, rgb(231 213 180 / 94%), rgb(201 177 133 / 93%));
  color: #2d2921;
  box-shadow:
    0 18px 50px rgb(0 0 0 / 36%),
    inset 0 0 60px rgb(118 84 42 / 12%);
}

.report-sheet::before {
  position: absolute;
  inset: 0;
  background-image:
    radial-gradient(circle at 15% 18%, rgb(120 95 56 / 7%) 0 2px, transparent 2.4px),
    radial-gradient(circle at 72% 31%, rgb(120 95 56 / 7%) 0 1.6px, transparent 2px);
  background-size: 90px 90px, 140px 140px;
  content: "";
  pointer-events: none;
}

.report-sheet.missed {
  border-color: rgb(188 109 81 / 64%);
}

.report-header {
  position: relative;
  display: flex;
  align-items: center;
  gap: 16px;
  border-bottom: 1px solid rgb(64 49 28 / 28%);
  padding-bottom: 15px;
}

.report-seal {
  display: grid;
  width: 48px;
  height: 48px;
  place-items: center;
  border: 2px solid rgb(145 53 43 / 56%);
  border-radius: 50%;
  color: rgb(145 53 43 / 72%);
  font-size: 0.68rem;
  letter-spacing: 0.2em;
  transform: rotate(-8deg);
}

.campaign-kicker {
  color: #7c6031;
}

.report-header h2 {
  margin: 0;
  color: #28241d;
  font-size: clamp(1.3rem, 3vw, 2rem);
  font-weight: 600;
}

.report-source {
  max-width: 42rem;
  margin: 22px 0 7px;
  color: #463b2a;
  font-family: "Iowan Old Style", Georgia, serif;
  font-size: clamp(1rem, 1.8vw, 1.25rem);
  line-height: 1.6;
}

.report-translation {
  margin: 0 0 20px;
  color: #756347;
  font-size: 0.8rem;
  font-style: italic;
}

.report-columns {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 26px;
}

.report-columns ul {
  margin: 0 0 19px;
  padding-left: 17px;
}

.report-columns li {
  margin-bottom: 8px;
  color: #514431;
  font-size: 0.8rem;
  line-height: 1.65;
}

.report-letter {
  border-left: 2px solid rgb(117 88 47 / 36%);
  padding-left: 18px;
}

.report-letter p:not(.campaign-kicker) {
  color: #5d4d36;
  font-family: "Iowan Old Style", Georgia, serif;
  font-size: 0.86rem;
  line-height: 1.7;
}

.report-letter-translation {
  font-family: inherit !important;
  font-size: 0.76rem !important;
  font-style: italic;
  opacity: 0.72;
}

.report-rows {
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
  border-top: 1px solid rgb(64 49 28 / 20%);
  margin-top: 18px;
  padding-top: 13px;
  color: #7c6a50;
  font-size: 0.7rem;
}

.campaign-report-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
}

.ending-strip {
  display: flex;
  align-items: center;
  gap: 12px;
  border: 1px solid rgb(219 184 117 / 32%);
  padding: 13px;
  background: rgb(18 22 23 / 70%);
  color: rgb(231 212 178 / 68%);
}

.ending-strip p {
  margin: 0;
  font-size: 0.78rem;
  line-height: 1.55;
}

.campaign-fallback {
  max-width: 42rem;
  margin: auto;
  padding: clamp(28px, 7vw, 72px);
}

.campaign-fallback h2 {
  margin: 0 0 13px;
  color: #f4e5cf;
  font-size: clamp(1.7rem, 4vw, 2.8rem);
  font-weight: 500;
}

.campaign-fallback p {
  color: rgb(228 208 175 / 68%);
  font-size: 0.9rem;
  line-height: 1.8;
}

.campaign-footer {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  border-top: 1px solid rgb(219 184 117 / 16%);
  padding: 10px clamp(18px, 3vw, 34px);
  background: rgb(8 12 15 / 58%);
  color: rgb(202 181 143 / 40%);
  font-size: 0.66rem;
}

.campaign-footer span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.campaign-message {
  margin: 13px clamp(18px, 3vw, 34px);
  border-left: 2px solid var(--gold);
  padding: 9px 12px;
  background: rgb(18 24 24 / 68%);
  color: rgb(232 213 178 / 74%);
  font-size: 0.78rem;
  z-index: 1;
}

.campaign-message.error {
  border-left-color: #cc7866;
  color: #ffd9cf;
}

@media (max-width: 900px) {
  .campaign-ribbon {
    grid-template-columns: auto minmax(0, 1fr) auto;
  }

  .campaign-phases {
    grid-column: 1 / -1;
    order: 3;
    justify-content: start;
  }

  .campaign-table,
  .campaign-operation,
  .campaign-stronghold {
    grid-template-columns: minmax(0, 1fr);
  }

  .campaign-map {
    min-height: 430px;
    padding: 28px;
  }

  .campaign-territory {
    overflow-y: visible;
    border-top: 1px solid rgb(220 186 121 / 20%);
    border-left: 0;
    padding: 24px 18px;
  }

  .campaign-route-map {
    min-height: 280px;
    border-right: 0;
    border-bottom: 1px solid rgb(220 186 121 / 18%);
    padding: 24px 18px;
  }

  .campaign-command-seats {
    padding: 22px 18px;
  }

  .inn-silhouette {
    min-height: 240px;
    border-right: 0;
    border-bottom: 1px solid rgb(219 184 117 / 18%);
  }

  .stronghold-copy {
    padding: 24px 18px;
  }

  .report-columns {
    grid-template-columns: minmax(0, 1fr);
  }

  .campaign-report {
    padding: 16px;
  }
}

@media (max-width: 560px) {
  .campaign-ribbon {
    gap: 10px;
    padding: 11px 14px;
  }

  .campaign-back {
    padding-right: 7px;
    font-size: 0;
  }

  .campaign-phase {
    padding: 4px 6px;
    font-size: 0.65rem;
  }

  .campaign-map {
    min-height: 360px;
    padding: 20px 16px;
  }

  .campaign-briefing h1 {
    font-size: 2rem;
  }

  .campaign-briefing p {
    font-size: 0.82rem;
  }

  .campaign-map-legend {
    display: none;
  }

  .task-copy dl div {
    grid-template-columns: minmax(0, 1fr);
  }

  .directive-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .route-timeline {
    overflow-x: auto;
    padding-bottom: 5px;
  }

  .campaign-footer {
    gap: 8px;
    padding: 9px 14px;
  }

  .report-sheet {
    padding: 18px 14px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .campaign-stage * {
    scroll-behavior: auto;
    transition: none !important;
  }
}
</style>
