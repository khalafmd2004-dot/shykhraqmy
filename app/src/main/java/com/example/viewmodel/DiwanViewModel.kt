package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackupManager
import com.example.data.BackupPreview
import com.example.data.DemoDataSeeder
import com.example.data.DiwanRepository
import com.example.data.friendlyArabicError
import com.example.model.AppSettings
import com.example.model.AuditLog
import com.example.model.Branch
import com.example.model.CaseMember
import com.example.model.CaseStatus
import com.example.model.DiyahCase
import com.example.model.Family
import com.example.model.Member
import com.example.model.MemberStatus
import com.example.model.Payment
import com.example.model.PaymentStatus
import com.example.model.StaffInvite
import com.example.model.Tribe
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.util.ClanFormatters
import com.example.util.DiyahMath
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
  val totalActiveMembers: Int = 0,
  val totalBranches: Int = 0,
  val totalFamilies: Int = 0,
  val adultsCount: Int = 0,
  val minorsCount: Int = 0,
  val openCasesCount: Int = 0,
  val totalRequiredAmount: Long = 0L,
  val totalCollectedAmount: Long = 0L,
  val totalRemainingAmount: Long = 0L,
  val unknownBirthDateCount: Int = 0,
  val totalDistributedSharesAmount: Long = 0L,
  val totalExemptedAmount: Long = 0L,
  val excludedPaidAmount: Long = 0L,
)

data class DiwanWorkspaceData(
  val profile: UserProfile? = null,
  val pendingInvites: List<StaffInvite> = emptyList(),
  val tribe: Tribe? = null,
  val settings: AppSettings = AppSettings(),
  val branches: List<Branch> = emptyList(),
  val families: List<Family> = emptyList(),
  val members: List<Member> = emptyList(),
  val cases: List<DiyahCase> = emptyList(),
  val caseMembers: List<CaseMember> = emptyList(),
  val payments: List<Payment> = emptyList(),
  val auditLogs: List<AuditLog> = emptyList(),
  val teamProfiles: List<UserProfile> = emptyList(),
  val teamInvites: List<StaffInvite> = emptyList(),
  val isPlatformOwner: Boolean = false,
  val platformSheikhs: List<UserProfile> = emptyList(),
  val metrics: DashboardMetrics = DashboardMetrics(),
  val hasDemoData: Boolean = false,
) {
  val branchesById: Map<String, Branch> get() = branches.associateBy { it.id }
  val familiesById: Map<String, Family> get() = families.associateBy { it.id }
  val membersById: Map<String, Member> get() = members.associateBy { it.id }
  val casesById: Map<String, DiyahCase> get() = cases.associateBy { it.id }
  val staffInvites: List<StaffInvite> get() = teamInvites.filter { it.role != com.example.model.UserRole.SHEIKH.name }
  val sheikhInvites: List<StaffInvite> get() = teamInvites.filter { it.role == com.example.model.UserRole.SHEIKH.name }
}

sealed interface UserEvent {
  data class Message(val text: String, val isError: Boolean = false) : UserEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class DiwanViewModel(
  private val repository: DiwanRepository,
  val currentUserId: String,
  val currentUserEmail: String,
  val currentUserName: String,
) : ViewModel() {

  private val demoSeeder = DemoDataSeeder(repository.db)
  private val backupManager = BackupManager(repository.db)

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _bootstrapError = MutableStateFlow<String?>(null)
  val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

  private val _events = MutableSharedFlow<UserEvent>(extraBufferCapacity = 8)
  val events = _events.asSharedFlow()

  private var lastSyncedStaffSet: Set<String> = emptySet()

  init {
    if (currentUserEmail.trim().lowercase(java.util.Locale.ROOT) == DiwanRepository.BOOTSTRAPPED_SHEIKH_EMAIL) {
      viewModelScope.launch {
        _isBusy.value = true
        val res = repository.ensureBootstrappedSheikh(currentUserEmail, currentUserName)
        _isBusy.value = false
        res.onSuccess {
          _bootstrapError.value = null
        }.onFailure { err ->
          val msg = friendlyArabicError(err)
          _bootstrapError.value = msg
          _events.emit(UserEvent.Message(msg, isError = true))
        }
      }
    }
  }

  private fun <T> Flow<T>.unwrapFirestoreCatch(tag: String): Flow<Result<T>> =
    this.map { Result.success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("DiwanVM", "Error observing $tag", rootError)
        emit(Result.failure(rootError))
      }

  private val profileResultFlow = repository.observeMyProfile(currentUserId).unwrapFirestoreCatch("profile")
  private val pendingInvitesFlow = repository.observeMyPendingInvites(currentUserId, currentUserEmail).unwrapFirestoreCatch("pendingInvites")

  private val coreStreamsFlow = combine(
    repository.observeTribes(currentUserId).unwrapFirestoreCatch("tribes"),
    repository.observeSettings(currentUserId).unwrapFirestoreCatch("settings"),
    repository.observeBranches(currentUserId).unwrapFirestoreCatch("branches"),
    repository.observeFamilies(currentUserId).unwrapFirestoreCatch("families"),
    repository.observeMembers(currentUserId).unwrapFirestoreCatch("members"),
  ) { t, s, b, f, m ->
    listOf(t, s, b, f, m)
  }

  private val financialStreamsFlow = combine(
    repository.observeCases(currentUserId).unwrapFirestoreCatch("cases"),
    repository.observeCaseMembers(currentUserId).unwrapFirestoreCatch("case_members"),
    repository.observePayments(currentUserId).unwrapFirestoreCatch("payments"),
    repository.observeAuditLogs(currentUserId).unwrapFirestoreCatch("audit_logs"),
  ) { c, cm, p, a ->
    listOf(c, cm, p, a)
  }

  private val isPlatformOwner: Boolean = DiwanRepository.isPlatformOwnerEmail(currentUserEmail)

  private val teamStreamsFlow = profileResultFlow.flatMapLatest { profileRes ->
    val prof = profileRes.getOrNull()
    if (prof != null && prof.isSheikhRole) {
      val platformSheikhsFlow = if (isPlatformOwner) {
        repository.observePlatformSheikhProfiles(currentUserId).unwrapFirestoreCatch("platform_sheikhs")
      } else {
        flowOf(Result.success(emptyList<UserProfile>()))
      }
      combine(
        repository.observeTeamProfiles(prof.ownerUid, currentUserId).unwrapFirestoreCatch("team_profiles"),
        repository.observeTeamInvites(prof.ownerUid, currentUserId).unwrapFirestoreCatch("team_invites"),
        platformSheikhsFlow,
      ) { tp, ti, ps -> Triple(tp, ti, ps) }
    } else {
      flowOf(
        Triple(
          Result.success(emptyList<UserProfile>()),
          Result.success(emptyList<StaffInvite>()),
          Result.success(emptyList<UserProfile>()),
        )
      )
    }
  }

  @Suppress("UNCHECKED_CAST")
  val workspaceState: StateFlow<UiState<DiwanWorkspaceData>> = combine(
    profileResultFlow,
    pendingInvitesFlow,
    coreStreamsFlow,
    financialStreamsFlow,
    teamStreamsFlow,
  ) { profileRes, invitesRes, coreList, finList, teamTriple ->
    val allErrors = listOfNotNull(
      profileRes.exceptionOrNull(),
      invitesRes.exceptionOrNull(),
      coreList.firstNotNullOfOrNull { it.exceptionOrNull() },
      finList.firstNotNullOfOrNull { it.exceptionOrNull() },
      teamTriple.first.exceptionOrNull(),
      teamTriple.second.exceptionOrNull(),
      teamTriple.third.exceptionOrNull(),
    )
    val profile = profileRes.getOrNull()
    val pendingInvites = invitesRes.getOrNull().orEmpty()

    if (profile == null && allErrors.isEmpty()) {
      return@combine UiState.Success(
        DiwanWorkspaceData(profile = null, pendingInvites = pendingInvites)
      )
    }

    if (profile == null && allErrors.isNotEmpty()) {
      return@combine UiState.Error(friendlyArabicError(allErrors.first()))
    }

    val tribes = (coreList[0] as Result<List<Tribe>>).getOrNull().orEmpty()
    val settingsList = (coreList[1] as Result<List<AppSettings>>).getOrNull().orEmpty()
    val branches = (coreList[2] as Result<List<Branch>>).getOrNull().orEmpty()
      .sortedBy { it.name }
    val families = (coreList[3] as Result<List<Family>>).getOrNull().orEmpty()
      .sortedBy { it.name }
    val members = (coreList[4] as Result<List<Member>>).getOrNull().orEmpty()
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    val cases = (finList[0] as Result<List<DiyahCase>>).getOrNull().orEmpty()
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    val caseMembers = (finList[1] as Result<List<CaseMember>>).getOrNull().orEmpty()
    val payments = (finList[2] as Result<List<Payment>>).getOrNull().orEmpty()
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    val auditLogs = (finList[3] as Result<List<AuditLog>>).getOrNull().orEmpty()
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }

    val teamProfiles = teamTriple.first.getOrNull().orEmpty()
    val teamInvites = teamTriple.second.getOrNull().orEmpty()
    val platformSheikhs = teamTriple.third.getOrNull().orEmpty()
      .filter { it.uid != currentUserId }

    val settings = settingsList.firstOrNull() ?: AppSettings()
    val threshold = ClanFormatters.effectiveAdultAgeThreshold(settings.adultAgeThreshold)
    val activeMembers = members.filter { it.status == MemberStatus.ACTIVE.name }
    val unknownBirthDates = activeMembers.count { !ClanFormatters.hasKnownBirthDate(it.birthDateMillis) }
    val adults = activeMembers.count { ClanFormatters.isAdult(it.birthDateMillis, threshold) }
    val minors = (activeMembers.size - adults - unknownBirthDates).coerceAtLeast(0)

    val openCases = cases.count { it.status == CaseStatus.OPEN.name }
    val financialSummary = DiyahMath.summarizeWorkspace(cases, caseMembers)

    val hasDemo = branches.any { it.demoData } ||
      families.any { it.demoData } ||
      members.any { it.demoData } ||
      cases.any { it.demoData }

    val firstError = allErrors.firstOrNull()
    if (firstError != null && tribes.isEmpty() && profile?.isSheikhRole == true) {
      return@combine UiState.Error(friendlyArabicError(firstError))
    }

    UiState.Success(
      DiwanWorkspaceData(
        profile = profile,
        pendingInvites = pendingInvites,
        tribe = tribes.firstOrNull(),
        settings = settings,
        branches = branches,
        families = families,
        members = members,
        cases = cases,
        caseMembers = caseMembers,
        payments = payments,
        auditLogs = auditLogs,
        teamProfiles = teamProfiles,
        teamInvites = teamInvites,
        isPlatformOwner = isPlatformOwner && (profile?.isSheikhRole == true),
        platformSheikhs = platformSheikhs,
        metrics = DashboardMetrics(
          totalActiveMembers = activeMembers.size,
          totalBranches = branches.count { !it.archived },
          totalFamilies = families.count { !it.archived },
          adultsCount = adults,
          minorsCount = minors,
          openCasesCount = openCases,
          totalRequiredAmount = financialSummary.totalTargetAmount,
          totalCollectedAmount = financialSummary.totalCollectedAmount,
          totalRemainingAmount = financialSummary.totalRemainingAmount,
          unknownBirthDateCount = unknownBirthDates,
          totalDistributedSharesAmount = financialSummary.totalDistributedSharesAmount,
          totalExemptedAmount = financialSummary.totalExemptedAmount,
          excludedPaidAmount = financialSummary.excludedPaidAmount,
        ),
        hasDemoData = hasDemo,
      )
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = UiState.Loading,
  )

  private fun runAction(successMessage: String, block: suspend () -> Result<Any?>) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = block()
      _isBusy.value = false
      res.onSuccess {
        _events.emit(UserEvent.Message(successMessage, isError = false))
      }.onFailure { err ->
        _events.emit(UserEvent.Message(friendlyArabicError(err), isError = true))
      }
    }
  }

  private fun actorLabel(data: DiwanWorkspaceData): String =
    data.profile?.displayName?.ifBlank { currentUserName } ?: currentUserName.ifBlank { "الإدارة" }

  fun retryBootstrapSheikh() {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.ensureBootstrappedSheikh(currentUserEmail, currentUserName)
      _isBusy.value = false
      res.onSuccess {
        _bootstrapError.value = null
        _events.emit(UserEvent.Message("تمت تهيئة حساب الشيخ والديوان بنجاح"))
      }.onFailure { err ->
        val msg = friendlyArabicError(err)
        _bootstrapError.value = msg
        _events.emit(UserEvent.Message(msg, isError = true))
      }
    }
  }

  fun checkAndAutoSyncTeam(data: DiwanWorkspaceData) {
    val profile = data.profile ?: return
    val tribe = data.tribe ?: return
    if (!profile.isSheikhRole) return
    val expectedStaff = (listOf(tribe.ownerUid) + data.teamProfiles
      .filter { it.status == com.example.model.UserStatus.ACTIVE.name }
      .map { it.uid }).toSet()
    val currentTribeStaff = tribe.staffUids.toSet()
    if (expectedStaff != currentTribeStaff && expectedStaff != lastSyncedStaffSet) {
      lastSyncedStaffSet = expectedStaff
      viewModelScope.launch {
        repository.syncStaffUidsAcrossWorkspace(tribe)
      }
    }
  }

  fun claimInvite(invite: StaffInvite) {
    runAction("تم قبول الدعوة وتفعيل الحساب بنجاح") {
      repository.claimInvite(invite, currentUserName)
    }
  }

  fun updateTribeProfile(data: DiwanWorkspaceData, newName: String, newDescription: String?) {
    val tribe = data.tribe ?: return
    runAction("تم تحديث اسم ووصف العشيرة بنجاح") {
      repository.updateTribeProfile(tribe, actorLabel(data), newName, newDescription)
    }
  }

  fun addBranch(data: DiwanWorkspaceData, name: String, notes: String?) {
    val tribe = data.tribe ?: return
    runAction("تمت إضافة الفخذ بنجاح") {
      repository.addBranch(tribe, actorLabel(data), name, notes)
    }
  }

  fun updateBranch(data: DiwanWorkspaceData, branch: Branch, newName: String, newNotes: String?) {
    runAction("تم تعديل بيانات الفخذ") {
      repository.updateBranch(branch, actorLabel(data), newName, newNotes)
    }
  }

  fun setBranchArchived(data: DiwanWorkspaceData, branch: Branch, archived: Boolean) {
    val msg = if (archived) "تمت أرشفة الفخذ (${branch.name})" else "تمت استعادة الفخذ (${branch.name})"
    runAction(msg) {
      repository.setBranchArchived(branch, actorLabel(data), archived)
    }
  }

  fun addFamily(
    data: DiwanWorkspaceData,
    branch: Branch,
    name: String,
    headPhone: String?,
    notes: String?,
  ) {
    val tribe = data.tribe ?: return
    runAction("تمت إضافة العائلة بنجاح") {
      repository.addFamily(tribe, branch, actorLabel(data), name, headPhone, notes)
    }
  }

  fun updateFamily(
    data: DiwanWorkspaceData,
    family: Family,
    newBranchId: String,
    newName: String,
    headPhone: String?,
    notes: String?,
  ) {
    runAction("تم تحديث بيانات العائلة") {
      repository.updateFamily(family, newBranchId, actorLabel(data), newName, headPhone, notes)
    }
  }

  fun setFamilyArchived(data: DiwanWorkspaceData, family: Family, archived: Boolean) {
    val msg = if (archived) "تمت أرشفة العائلة (${family.name})" else "تمت استعادة العائلة (${family.name})"
    runAction(msg) {
      repository.setFamilyArchived(
        family = family,
        parentBranch = data.branchesById[family.branchId],
        actorName = actorLabel(data),
        archived = archived,
      )
    }
  }

  fun addMember(
    data: DiwanWorkspaceData,
    fullName: String,
    birthDateMillis: Long,
    primaryPhone: String,
    secondaryPhone: String?,
    branchId: String,
    familyId: String,
    notes: String?,
    consentRecorded: Boolean,
  ) {
    val tribe = data.tribe ?: return
    val duplicates = ClanFormatters.findDuplicateMembersByName(fullName, data.members)
    if (duplicates.isNotEmpty()) {
      _events.tryEmit(
        UserEvent.Message(
          text = "لا يمكن الحفظ: يوجد فرد مسجل بهذا الاسم مسبقاً (${duplicates.first().fullLineageName}).",
          isError = true,
        )
      )
      return
    }
    val existingNums = data.members.map { it.membershipNumber }.toSet()
    val membershipNum = ClanFormatters.generateMembershipNumber(existingNums)
    runAction("تمت إضافة الفرد برقم عضوية $membershipNum") {
      repository.addMember(
        tribe = tribe,
        actorName = actorLabel(data),
        membershipNumber = membershipNum,
        fullName = fullName,
        birthDateMillis = birthDateMillis,
        primaryPhone = primaryPhone,
        secondaryPhone = secondaryPhone,
        branchId = branchId,
        familyId = familyId,
        notes = notes,
        consentRecorded = consentRecorded,
      )
    }
  }

  fun updateMember(
    data: DiwanWorkspaceData,
    member: Member,
    fullName: String,
    birthDateMillis: Long,
    primaryPhone: String,
    secondaryPhone: String?,
    branchId: String,
    familyId: String,
    notes: String?,
  ) {
    val duplicates = ClanFormatters.findDuplicateMembersByName(
      fullName = fullName,
      existingMembers = data.members,
      excludeMemberId = member.id,
    )
    if (duplicates.isNotEmpty()) {
      _events.tryEmit(
        UserEvent.Message(
          text = "لا يمكن الحفظ: يوجد فرد آخر مسجل بهذا الاسم مسبقاً (${duplicates.first().fullLineageName}).",
          isError = true,
        )
      )
      return
    }
    runAction("تم تحديث بيانات الفرد بنجاح") {
      repository.updateMember(
        existingMember = member,
        actorName = actorLabel(data),
        fullName = fullName,
        birthDateMillis = birthDateMillis,
        primaryPhone = primaryPhone,
        secondaryPhone = secondaryPhone,
        branchId = branchId,
        familyId = familyId,
        notes = notes,
      )
    }
  }

  fun setMemberStatus(data: DiwanWorkspaceData, member: Member, newStatus: MemberStatus) {
    val msg = if (newStatus == MemberStatus.ARCHIVED) "تمت أرشفة السجل" else "تمت استعادة السجل"
    runAction(msg) {
      repository.setMemberStatus(member, actorLabel(data), newStatus)
    }
  }

  fun createDiyahCase(
    data: DiwanWorkspaceData,
    title: String,
    description: String?,
    targetAmount: Long,
    shares: List<DiwanRepository.MemberShareDraft>,
    selectionSummary: String? = null,
    excludedSummary: String? = null,
    onCreated: (String) -> Unit,
  ) {
    val tribe = data.tribe ?: return
    val existingRefs = data.cases.map { it.referenceNumber }.toSet()
    val refNum = ClanFormatters.generateCaseReference(existingRefs)
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.createDiyahCase(
        tribe = tribe,
        actorName = actorLabel(data),
        referenceNumber = refNum,
        title = title,
        description = description,
        targetAmount = targetAmount,
        shares = shares,
        selectionSummary = selectionSummary,
        excludedSummary = excludedSummary,
      )
      _isBusy.value = false
      res.onSuccess { caseId ->
        _events.emit(UserEvent.Message("تم اعتماد الدية برقم مرجعي $refNum"))
        onCreated(caseId)
      }.onFailure { err ->
        _events.emit(UserEvent.Message(friendlyArabicError(err), isError = true))
      }
    }
  }

  fun updateCaseStatus(data: DiwanWorkspaceData, diyahCase: DiyahCase, newStatus: CaseStatus) {
    runAction("تم تحديث حالة القضية إلى ${newStatus.arabicLabel}") {
      repository.updateCaseStatus(diyahCase, actorLabel(data), newStatus)
    }
  }

  fun updateDiyahCase(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    newTitle: String,
    newDescription: String?,
    newTargetAmount: Long,
  ) {
    runAction("تم تعديل بيانات الدية بنجاح") {
      repository.updateDiyahCase(
        diyahCase = diyahCase,
        actorName = actorLabel(data),
        newTitle = newTitle,
        newDescription = newDescription,
        newTargetAmount = newTargetAmount,
      )
    }
  }

  fun cancelUncollectedCase(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    reason: String,
    onCancelled: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.cancelUncollectedCase(diyahCase, actorLabel(data), reason)
      _isBusy.value = false
      res.onSuccess {
        _events.emit(UserEvent.Message("تم إلغاء الدية غير المحصّلة وتوثيق ذلك في سجل التدقيق"))
        onCancelled()
      }.onFailure { err ->
        _events.emit(UserEvent.Message(friendlyArabicError(err), isError = true))
      }
    }
  }

  fun addMembersToCase(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    existingCaseMembers: List<CaseMember>,
    newDrafts: List<DiwanRepository.MemberShareDraft>,
    selectionSummary: String? = null,
  ) {
    runAction("تمت إضافة المشمولين وتحديث إجمالي الدية") {
      repository.addMembersToCase(
        diyahCase = diyahCase,
        actorName = actorLabel(data),
        existingCaseMembers = existingCaseMembers,
        newDrafts = newDrafts,
        selectionSummary = selectionSummary,
      )
    }
  }

  fun excludeMemberFromCase(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    reason: String,
  ) {
    runAction("تم استبعاد الفرد وتصنيفه كغير مشمول بالدية") {
      repository.excludeMemberFromCase(diyahCase, caseMember, actorLabel(data), reason)
    }
  }

  fun markMemberRefused(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    reason: String,
    notes: String?,
  ) {
    runAction("تم توثيق الامتناع عن الدفع مع بقاء الحصة في المتبقي") {
      repository.markMemberRefused(diyahCase, caseMember, actorLabel(data), reason, notes)
    }
  }

  fun restoreCaseMember(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    targetShareAmount: Long,
  ) {
    runAction("تمت إعادة شمول الفرد في الدية") {
      repository.restoreCaseMember(diyahCase, caseMember, actorLabel(data), targetShareAmount)
    }
  }

  fun updateCaseMemberShare(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    newShareAmount: Long,
  ) {
    runAction("تم تحديث حصة الفرد بنجاح") {
      repository.updateCaseMemberShare(diyahCase, caseMember, actorLabel(data), newShareAmount)
    }
  }

  fun recalculateCasePerHeadShares(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    caseMembers: List<CaseMember>,
  ) {
    runAction("تمت إعادة توزيع الدية بالتساوي على عدد الرؤوس المشمولة") {
      repository.recalculateCasePerHeadShares(diyahCase, caseMembers, actorLabel(data))
    }
  }

  fun recordPayment(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    amount: Long,
    paymentDateMillis: Long,
    receiverName: String,
    receiptNumber: String?,
    notes: String?,
  ) {
    runAction("تم تسجيل الدفعة وتحديث الرصيد بنجاح") {
      repository.recordPayment(
        diyahCase = diyahCase,
        caseMember = caseMember,
        actorName = actorLabel(data),
        amount = amount,
        paymentDateMillis = paymentDateMillis,
        receiverName = receiverName,
        receiptNumber = receiptNumber,
        notes = notes,
      )
    }
  }

  fun reversePayment(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    payment: Payment,
    reason: String,
  ) {
    if (data.payments.any { it.reversedPaymentId == payment.id }) {
      viewModelScope.launch {
        _events.emit(UserEvent.Message("تم عكس هذه الدفعة مسبقاً.", isError = true))
      }
      return
    }
    runAction("تم عكس وتصحيح الدفعة وتوثيقها في سجل التدقيق") {
      repository.reversePayment(diyahCase, caseMember, payment, actorLabel(data), reason)
    }
  }

  fun exemptCaseMember(
    data: DiwanWorkspaceData,
    diyahCase: DiyahCase,
    caseMember: CaseMember,
    reason: String,
    approvedBy: String? = null,
  ) {
    runAction("تم توثيق الإعفاء الإداري بنجاح") {
      repository.exemptCaseMember(diyahCase, caseMember, actorLabel(data), reason, approvedBy)
    }
  }

  fun updateSettings(
    data: DiwanWorkspaceData,
    adultAgeThreshold: Long,
    privacyPolicyText: String,
    retentionPolicyDays: Long,
  ) {
    runAction("تم حفظ الإعدادات بنجاح") {
      repository.updateSettings(data.settings, actorLabel(data), adultAgeThreshold, privacyPolicyText, retentionPolicyDays)
    }
  }

  fun createStaffInvite(
    data: DiwanWorkspaceData,
    email: String,
    staffName: String,
    canManageMembers: Boolean,
    canManageCases: Boolean,
    canRecordPayments: Boolean,
    canViewReports: Boolean,
  ) {
    val tribe = data.tribe ?: return
    runAction("تم إرسال الدعوة بنجاح") {
      repository.createStaffInvite(
        tribe = tribe,
        actorName = actorLabel(data),
        email = email,
        staffName = staffName,
        canManageMembers = canManageMembers,
        canManageCases = canManageCases,
        canRecordPayments = canRecordPayments,
        canViewReports = canViewReports,
      )
    }
  }

  fun updateStaffPermissions(
    data: DiwanWorkspaceData,
    staffProfile: UserProfile,
    active: Boolean,
    canManageMembers: Boolean,
    canManageCases: Boolean,
    canRecordPayments: Boolean,
    canViewReports: Boolean,
  ) {
    val tribe = data.tribe ?: return
    runAction("تم تحديث صلاحيات الموظف ومزامنة الديوان") {
      repository.updateStaffPermissions(
        tribe, staffProfile, actorLabel(data),
        active, canManageMembers, canManageCases, canRecordPayments, canViewReports
      )
    }
  }

  fun revokeInvite(data: DiwanWorkspaceData, invite: StaffInvite) {
    val tribe = data.tribe ?: return
    runAction("تم إلغاء الدعوة") {
      repository.revokeInvite(tribe, invite, actorLabel(data))
    }
  }

  fun createSheikhInvite(
    data: DiwanWorkspaceData,
    email: String,
    sheikhName: String,
    tribeName: String,
  ) {
    val tribe = data.tribe ?: return
    runAction("تم إرسال دعوة الشيخ وتخصيص ديوان «${tribeName.trim()}»") {
      repository.createSheikhInvite(
        ownerTribe = tribe,
        actorName = actorLabel(data),
        email = email,
        sheikhName = sheikhName,
        tribeName = tribeName,
      )
    }
  }

  fun updateSheikhStatus(
    data: DiwanWorkspaceData,
    sheikhProfile: UserProfile,
    active: Boolean,
  ) {
    val tribe = data.tribe ?: return
    runAction(if (active) "تم تفعيل حساب الشيخ" else "تم إيقاف حساب الشيخ مؤقتاً") {
      repository.updateSheikhStatus(tribe, sheikhProfile, actorLabel(data), active)
    }
  }

  fun syncWorkspaceStaff(data: DiwanWorkspaceData) {
    val tribe = data.tribe ?: return
    runAction("تمت مزامنة صلاحيات الفريق على كافة السجلات") {
      repository.syncStaffUidsAcrossWorkspace(tribe)
    }
  }

  fun seedDemoData(data: DiwanWorkspaceData) {
    val tribe = data.tribe ?: return
    runAction("تم تحميل البيانات التجريبية (3 أفخاذ، 5 عوائل، 20 فرداً، 3 ديات)") {
      demoSeeder.seedDemoData(tribe, actorLabel(data))
    }
  }

  fun clearDemoData(data: DiwanWorkspaceData) {
    val tribe = data.tribe ?: return
    runAction("تم حذف جميع البيانات التجريبية بأمان") {
      demoSeeder.clearDemoData(tribe, actorLabel(data))
    }
  }

  fun parseBackupPreview(jsonText: String): Result<BackupPreview> =
    backupManager.parsePreview(jsonText)

  fun restoreBackup(data: DiwanWorkspaceData, jsonText: String) {
    val tribe = data.tribe ?: return
    viewModelScope.launch {
      _isBusy.value = true
      val res = backupManager.restoreBackup(tribe, actorLabel(data), jsonText)
      _isBusy.value = false
      res.onSuccess { summary ->
        val msg = "تمت الاستعادة بنجاح: إنشاء ${summary.createdCount}، تحديث ${summary.updatedCount}، وحفظ ${summary.preservedAuditLogsCount} سجل تدقيق."
        _events.emit(UserEvent.Message(msg, isError = false))
      }.onFailure { err ->
        _events.emit(UserEvent.Message(friendlyArabicError(err), isError = true))
      }
    }
  }
}
