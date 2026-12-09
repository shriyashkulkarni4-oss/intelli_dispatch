class AuthUser {
  final String uid;
  final String name;
  final String email;
  final String role;

  const AuthUser({
    required this.uid,
    required this.name,
    required this.email,
    this.role = 'Workspace Member',
  });

  Map<String, dynamic> toJson() => {
        'uid': uid,
        'name': name,
        'email': email,
        'role': role,
      };

  factory AuthUser.fromJson(Map<String, dynamic> json) => AuthUser(
        uid: (json['uid'] ?? '').toString(),
        name: (json['name'] ?? 'User').toString(),
        email: (json['email'] ?? '').toString(),
        role: (json['role'] ?? 'Workspace Member').toString(),
      );
}

class WorkspaceUserView {
  final String name;
  final String email;
  final String availabilityMode;
  final String statusNote;
  final String lastSeenAt;
  final String assignedRole;

  const WorkspaceUserView({
    required this.name,
    required this.email,
    required this.availabilityMode,
    required this.statusNote,
    required this.lastSeenAt,
    required this.assignedRole,
  });

  factory WorkspaceUserView.fromJson(Map<String, dynamic> json) =>
      WorkspaceUserView(
        name: (json['name'] ?? '').toString(),
        email: (json['email'] ?? '').toString(),
        availabilityMode: (json['availabilityMode'] ?? 'AVAILABLE').toString(),
        statusNote: (json['statusNote'] ?? '').toString(),
        lastSeenAt: (json['lastSeenAt'] ?? '').toString(),
        assignedRole: (json['assignedRole'] ?? 'Auto').toString(),
      );

  WorkspaceUserView copyWith({String? assignedRole}) => WorkspaceUserView(
        name: name,
        email: email,
        availabilityMode: availabilityMode,
        statusNote: statusNote,
        lastSeenAt: lastSeenAt,
        assignedRole: assignedRole ?? this.assignedRole,
      );
}

class PriorityBreakdown {
  final double baseScore;
  final double effectiveScore;
  final double urgencyPoints;
  final double senderPoints;
  final double deadlinePoints;
  final double platformPoints;
  final double availabilityAdjustment;
  final bool vipSender;
  final bool deferredByAvailability;
  final String availabilityDecision;
  final List<String> reasons;

  const PriorityBreakdown({
    required this.baseScore,
    required this.effectiveScore,
    required this.urgencyPoints,
    required this.senderPoints,
    required this.deadlinePoints,
    required this.platformPoints,
    required this.availabilityAdjustment,
    required this.vipSender,
    required this.deferredByAvailability,
    required this.availabilityDecision,
    required this.reasons,
  });

  factory PriorityBreakdown.fromJson(Map<String, dynamic> json) =>
      PriorityBreakdown(
        baseScore: (json['baseScore'] as num?)?.toDouble() ?? 0,
        effectiveScore: (json['effectiveScore'] as num?)?.toDouble() ?? 0,
        urgencyPoints: (json['urgencyPoints'] as num?)?.toDouble() ?? 0,
        senderPoints: (json['senderPoints'] as num?)?.toDouble() ?? 0,
        deadlinePoints: (json['deadlinePoints'] as num?)?.toDouble() ?? 0,
        platformPoints: (json['platformPoints'] as num?)?.toDouble() ?? 0,
        availabilityAdjustment:
            (json['availabilityAdjustment'] as num?)?.toDouble() ?? 0,
        vipSender: json['vipSender'] == true,
        deferredByAvailability: json['deferredByAvailability'] == true,
        availabilityDecision: (json['availabilityDecision'] ?? '').toString(),
        reasons: (json['reasons'] as List?)
                ?.map((e) => e.toString())
                .toList() ??
            const [],
      );
}

class RankedNotification {
  final int id;
  final String platform;
  final String? externalId;
  final String sender;
  final String message;
  final String sourceType;
  final String senderType;
  final String category;
  final int urgency;
  final int baseImportance;
  final double deadlineHours;
  final double priorityScore;
  final String status;
  final int attempts;
  final String? failureReason;
  final int processingCostMs;
  final String channel;
  final String recipientUser;
  final String createdAt;
  final String? prioritizedAt;
  final String? processedAt;
  final String? ratingSource;
  final String? aiReason;
  final PriorityBreakdown breakdown;

  const RankedNotification({
    required this.id,
    required this.platform,
    this.externalId,
    required this.sender,
    required this.message,
    required this.sourceType,
    required this.senderType,
    required this.category,
    required this.urgency,
    required this.baseImportance,
    required this.deadlineHours,
    required this.priorityScore,
    required this.status,
    required this.attempts,
    this.failureReason,
    required this.processingCostMs,
    required this.channel,
    required this.recipientUser,
    required this.createdAt,
    this.prioritizedAt,
    this.processedAt,
    this.ratingSource,
    this.aiReason,
    required this.breakdown,
  });

  factory RankedNotification.fromJson(Map<String, dynamic> json) =>
      RankedNotification(
        id: (json['id'] as num?)?.toInt() ?? 0,
        platform: (json['platform'] ?? 'manual').toString(),
        externalId: json['externalId']?.toString(),
        sender: (json['sender'] ?? 'Unknown').toString(),
        message: (json['message'] ?? '').toString(),
        sourceType: (json['sourceType'] ?? 'Chat').toString(),
        senderType: (json['senderType'] ?? 'User').toString(),
        category: (json['category'] ?? 'General').toString(),
        urgency: (json['urgency'] as num?)?.toInt() ?? 3,
        baseImportance: (json['baseImportance'] as num?)?.toInt() ?? 3,
        deadlineHours: (json['deadlineHours'] as num?)?.toDouble() ?? 24,
        priorityScore: (json['priorityScore'] as num?)?.toDouble() ?? 50,
        status: (json['status'] ?? 'PRIORITIZED').toString(),
        attempts: (json['attempts'] as num?)?.toInt() ?? 0,
        failureReason: json['failureReason']?.toString(),
        processingCostMs: (json['processingCostMs'] as num?)?.toInt() ?? 15,
        channel: (json['channel'] ?? '').toString(),
        recipientUser: (json['recipientUser'] ?? '').toString(),
        createdAt: (json['createdAt'] ?? '').toString(),
        prioritizedAt: json['prioritizedAt']?.toString(),
        processedAt: json['processedAt']?.toString(),
        ratingSource: json['ratingSource']?.toString(),
        aiReason: json['aiReason']?.toString(),
        breakdown: PriorityBreakdown.fromJson(
          (json['breakdown'] as Map<String, dynamic>?) ?? const {},
        ),
      );
}

class DaaInsightsReport {
  final int itemCount;
  final int? heapTopId;
  final double heapTopScore;
  final int priorityInversions;
  final List<int> quickselectTopKIds;
  final double edfMaxLatenessMs;
  final int edfMissedDeadlines;
  final int knapsackBudgetMs;
  final List<int> knapsackSelectedIds;
  final double knapsackTotalValue;
  final int knapsackTotalCostMs;

  const DaaInsightsReport({
    required this.itemCount,
    this.heapTopId,
    required this.heapTopScore,
    required this.priorityInversions,
    required this.quickselectTopKIds,
    required this.edfMaxLatenessMs,
    required this.edfMissedDeadlines,
    required this.knapsackBudgetMs,
    required this.knapsackSelectedIds,
    required this.knapsackTotalValue,
    required this.knapsackTotalCostMs,
  });

  factory DaaInsightsReport.fromJson(Map<String, dynamic> json) =>
      DaaInsightsReport(
        itemCount: (json['itemCount'] as num?)?.toInt() ?? 0,
        heapTopId: (json['heapTopId'] as num?)?.toInt(),
        heapTopScore: (json['heapTopScore'] as num?)?.toDouble() ?? 0,
        priorityInversions: (json['priorityInversions'] as num?)?.toInt() ?? 0,
        quickselectTopKIds: (json['quickselectTopKIds'] as List?)
                ?.map((e) => (e as num).toInt())
                .toList() ??
            const [],
        edfMaxLatenessMs: (json['edfMaxLatenessMs'] as num?)?.toDouble() ?? 0,
        edfMissedDeadlines:
            (json['edfMissedDeadlines'] as num?)?.toInt() ?? 0,
        knapsackBudgetMs: (json['knapsackBudgetMs'] as num?)?.toInt() ?? 150,
        knapsackSelectedIds: (json['knapsackSelectedIds'] as List?)
                ?.map((e) => (e as num).toInt())
                .toList() ??
            const [],
        knapsackTotalValue:
            (json['knapsackTotalValue'] as num?)?.toDouble() ?? 0,
        knapsackTotalCostMs:
            (json['knapsackTotalCostMs'] as num?)?.toInt() ?? 0,
      );
}

class AvailabilityState {
  final String mode;
  final String statusNote;
  final int busyThreshold;
  final int focusThreshold;
  final int dndThreshold;
  final List<String> vipSenders;
  final Map<String, int> platformWeights;
  final String updatedAt;

  const AvailabilityState({
    required this.mode,
    required this.statusNote,
    required this.busyThreshold,
    required this.focusThreshold,
    required this.dndThreshold,
    required this.vipSenders,
    required this.platformWeights,
    required this.updatedAt,
  });

  factory AvailabilityState.fromJson(Map<String, dynamic> json) {
    final weightsRaw =
        (json['platformWeights'] as Map<String, dynamic>?) ?? const {};
    return AvailabilityState(
      mode: (json['mode'] ?? 'AVAILABLE').toString(),
      statusNote: (json['statusNote'] ?? '').toString(),
      busyThreshold: (json['busyThreshold'] as num?)?.toInt() ?? 58,
      focusThreshold: (json['focusThreshold'] as num?)?.toInt() ?? 70,
      dndThreshold: (json['dndThreshold'] as num?)?.toInt() ?? 88,
      vipSenders: (json['vipSenders'] as List?)
              ?.map((e) => e.toString())
              .toList() ??
          const [],
      platformWeights: weightsRaw.map(
        (k, v) => MapEntry(k, (v as num?)?.toInt() ?? 0),
      ),
      updatedAt: (json['updatedAt'] ?? '').toString(),
    );
  }
}

class QueueStatusResponse {
  final String activeStrategy;
  final List<String> availableStrategies;
  final int queuedCount;
  final int maxObservedSize;
  final int totalEnqueued;
  final int totalDequeued;
  final Map<String, int> statusCounts;

  const QueueStatusResponse({
    required this.activeStrategy,
    required this.availableStrategies,
    required this.queuedCount,
    required this.maxObservedSize,
    required this.totalEnqueued,
    required this.totalDequeued,
    required this.statusCounts,
  });

  factory QueueStatusResponse.fromJson(Map<String, dynamic> json) {
    final countsRaw =
        (json['statusCounts'] as Map<String, dynamic>?) ?? const {};
    return QueueStatusResponse(
      activeStrategy: (json['activeStrategy'] ?? 'CUSTOM_BINARY_HEAP').toString(),
      availableStrategies: (json['availableStrategies'] as List?)
              ?.map((e) => e.toString())
              .toList() ??
          const [
            'CUSTOM_BINARY_HEAP',
            'HEAP_PRIORITY_QUEUE',
            'SORTED_LIST',
            'FIFO'
          ],
      queuedCount: (json['queuedCount'] as num?)?.toInt() ?? 0,
      maxObservedSize: (json['maxObservedSize'] as num?)?.toInt() ?? 0,
      totalEnqueued: (json['totalEnqueued'] as num?)?.toInt() ?? 0,
      totalDequeued: (json['totalDequeued'] as num?)?.toInt() ?? 0,
      statusCounts: countsRaw.map(
        (k, v) => MapEntry(k, (v as num?)?.toInt() ?? 0),
      ),
    );
  }
}

class DeliveryConfig {
  final int workerCount;
  final int batchSize;
  final int maxRetries;
  final int simulatedLatencyMs;
  final double failureRate;

  const DeliveryConfig({
    required this.workerCount,
    required this.batchSize,
    required this.maxRetries,
    required this.simulatedLatencyMs,
    required this.failureRate,
  });

  factory DeliveryConfig.fromJson(Map<String, dynamic> json) => DeliveryConfig(
        workerCount: (json['workerCount'] as num?)?.toInt() ?? 4,
        batchSize: (json['batchSize'] as num?)?.toInt() ?? 100,
        maxRetries: (json['maxRetries'] as num?)?.toInt() ?? 3,
        simulatedLatencyMs: (json['simulatedLatencyMs'] as num?)?.toInt() ?? 5,
        failureRate: (json['failureRate'] as num?)?.toDouble() ?? 0.0,
      );
}

class MetricsSnapshot {
  final int totalProcessed;
  final int sentCount;
  final int failedCount;
  final double throughputPerSec;
  final double avgQueueWaitMs;
  final double avgProcessingTimeMs;
  final int maxQueueSize;
  final String activeQueueStrategy;
  final int storedLogCount;
  final double lastCompressionRatio;

  const MetricsSnapshot({
    required this.totalProcessed,
    required this.sentCount,
    required this.failedCount,
    required this.throughputPerSec,
    required this.avgQueueWaitMs,
    required this.avgProcessingTimeMs,
    required this.maxQueueSize,
    required this.activeQueueStrategy,
    required this.storedLogCount,
    required this.lastCompressionRatio,
  });

  factory MetricsSnapshot.fromJson(Map<String, dynamic> json) =>
      MetricsSnapshot(
        totalProcessed: (json['totalProcessed'] as num?)?.toInt() ?? 0,
        sentCount: (json['sentCount'] as num?)?.toInt() ?? 0,
        failedCount: (json['failedCount'] as num?)?.toInt() ?? 0,
        throughputPerSec:
            (json['throughputPerSec'] as num?)?.toDouble() ?? 0.0,
        avgQueueWaitMs: (json['avgQueueWaitMs'] as num?)?.toDouble() ?? 0.0,
        avgProcessingTimeMs:
            (json['avgProcessingTimeMs'] as num?)?.toDouble() ?? 0.0,
        maxQueueSize: (json['maxQueueSize'] as num?)?.toInt() ?? 0,
        activeQueueStrategy: (json['activeQueueStrategy'] ?? '').toString(),
        storedLogCount: (json['storedLogCount'] as num?)?.toInt() ?? 0,
        lastCompressionRatio:
            (json['lastCompressionRatio'] as num?)?.toDouble() ?? 1.0,
      );
}

class ProcessingLogEntry {
  final int id;
  final int notificationId;
  final String platform;
  final String status;
  final int attempts;
  final int queueWaitMs;
  final int processingTimeMs;
  final String? failureReason;
  final String loggedAt;

  const ProcessingLogEntry({
    required this.id,
    required this.notificationId,
    required this.platform,
    required this.status,
    required this.attempts,
    required this.queueWaitMs,
    required this.processingTimeMs,
    this.failureReason,
    required this.loggedAt,
  });

  factory ProcessingLogEntry.fromJson(Map<String, dynamic> json) =>
      ProcessingLogEntry(
        id: (json['id'] as num?)?.toInt() ?? 0,
        notificationId: (json['notificationId'] as num?)?.toInt() ?? 0,
        platform: (json['platform'] ?? '').toString(),
        status: (json['status'] ?? '').toString(),
        attempts: (json['attempts'] as num?)?.toInt() ?? 0,
        queueWaitMs: (json['queueWaitMs'] as num?)?.toInt() ?? 0,
        processingTimeMs: (json['processingTimeMs'] as num?)?.toInt() ?? 0,
        failureReason: json['failureReason']?.toString(),
        loggedAt: (json['loggedAt'] ?? '').toString(),
      );
}

class LogCompressionReport {
  final int logEntriesCompressed;
  final int originalBytes;
  final int compressedDataBytes;
  final int headerBytes;
  final int totalCompressedBytes;
  final int huffmanEncodedBits;
  final int fixedWidthBaselineBits;
  final double dataCompressionRatio;
  final double totalCompressionRatio;
  final double spaceSavingsPercent;
  final bool roundtripVerified;

  const LogCompressionReport({
    required this.logEntriesCompressed,
    required this.originalBytes,
    required this.compressedDataBytes,
    required this.headerBytes,
    required this.totalCompressedBytes,
    required this.huffmanEncodedBits,
    required this.fixedWidthBaselineBits,
    required this.dataCompressionRatio,
    required this.totalCompressionRatio,
    required this.spaceSavingsPercent,
    required this.roundtripVerified,
  });

  factory LogCompressionReport.fromJson(Map<String, dynamic> json) =>
      LogCompressionReport(
        logEntriesCompressed:
            (json['logEntriesCompressed'] as num?)?.toInt() ?? 0,
        originalBytes: (json['originalBytes'] as num?)?.toInt() ?? 0,
        compressedDataBytes:
            (json['compressedDataBytes'] as num?)?.toInt() ?? 0,
        headerBytes: (json['headerBytes'] as num?)?.toInt() ?? 0,
        totalCompressedBytes:
            (json['totalCompressedBytes'] as num?)?.toInt() ?? 0,
        huffmanEncodedBits: (json['huffmanEncodedBits'] as num?)?.toInt() ?? 0,
        fixedWidthBaselineBits:
            (json['fixedWidthBaselineBits'] as num?)?.toInt() ?? 0,
        dataCompressionRatio:
            (json['dataCompressionRatio'] as num?)?.toDouble() ?? 1,
        totalCompressionRatio:
            (json['totalCompressionRatio'] as num?)?.toDouble() ?? 1,
        spaceSavingsPercent:
            (json['spaceSavingsPercent'] as num?)?.toDouble() ?? 0,
        roundtripVerified: json['roundtripVerified'] == true,
      );
}

class BenchmarkResponse {
  final String module;
  final String strategy;
  final String workload;
  final int n;
  final int batchSize;
  final int workers;
  final String status;
  final int warmupRuns;
  final int measuredRuns;
  final double meanTimeMs;
  final double stdevTimeMs;
  final List<double> runTimesMs;
  final double meanThroughputPerSec;
  final double stdevThroughputPerSec;
  final double avgQueueWaitMs;
  final double avgProcessingTimeMs;
  final int maxQueueSize;

  const BenchmarkResponse({
    required this.module,
    required this.strategy,
    required this.workload,
    required this.n,
    required this.batchSize,
    required this.workers,
    required this.status,
    required this.warmupRuns,
    required this.measuredRuns,
    required this.meanTimeMs,
    required this.stdevTimeMs,
    required this.runTimesMs,
    required this.meanThroughputPerSec,
    required this.stdevThroughputPerSec,
    required this.avgQueueWaitMs,
    required this.avgProcessingTimeMs,
    required this.maxQueueSize,
  });

  factory BenchmarkResponse.fromJson(Map<String, dynamic> json) =>
      BenchmarkResponse(
        module: (json['module'] ?? '').toString(),
        strategy: (json['strategy'] ?? '').toString(),
        workload: (json['workload'] ?? '').toString(),
        n: (json['n'] as num?)?.toInt() ?? 0,
        batchSize: (json['batchSize'] as num?)?.toInt() ?? 0,
        workers: (json['workers'] as num?)?.toInt() ?? 0,
        status: (json['status'] ?? '').toString(),
        warmupRuns: (json['warmupRuns'] as num?)?.toInt() ?? 0,
        measuredRuns: (json['measuredRuns'] as num?)?.toInt() ?? 0,
        meanTimeMs: (json['meanTimeMs'] as num?)?.toDouble() ?? 0,
        stdevTimeMs: (json['stdevTimeMs'] as num?)?.toDouble() ?? 0,
        runTimesMs: (json['runTimesMs'] as List?)
                ?.map((e) => (e as num).toDouble())
                .toList() ??
            const [],
        meanThroughputPerSec:
            (json['meanThroughputPerSec'] as num?)?.toDouble() ?? 0,
        stdevThroughputPerSec:
            (json['stdevThroughputPerSec'] as num?)?.toDouble() ?? 0,
        avgQueueWaitMs: (json['avgQueueWaitMs'] as num?)?.toDouble() ?? 0,
        avgProcessingTimeMs:
            (json['avgProcessingTimeMs'] as num?)?.toDouble() ?? 0,
        maxQueueSize: (json['maxQueueSize'] as num?)?.toInt() ?? 0,
      );
}

class SystemIntegrationsStatus {
  final bool aiConfigured;
  final String aiProvider;
  final String aiModel;
  final bool firebaseConfigured;
  final String firebaseHost;

  const SystemIntegrationsStatus({
    required this.aiConfigured,
    required this.aiProvider,
    required this.aiModel,
    required this.firebaseConfigured,
    required this.firebaseHost,
  });

  factory SystemIntegrationsStatus.fromJson(Map<String, dynamic> json) =>
      SystemIntegrationsStatus(
        aiConfigured: json['aiConfigured'] == true,
        aiProvider: (json['aiProvider'] ?? 'gemini').toString(),
        aiModel: (json['aiModel'] ?? 'gemini-2.5-flash').toString(),
        firebaseConfigured: json['firebaseConfigured'] == true,
        firebaseHost: (json['firebaseHost'] ?? '').toString(),
      );
}

class LiveEventLog {
  final String id;
  final String timestamp;
  final String message;

  const LiveEventLog({
    required this.id,
    required this.timestamp,
    required this.message,
  });
}
