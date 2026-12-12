package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DiwanRepository
import com.example.model.CaseMember
import com.example.model.DiyahCase
import com.example.model.Member
import com.example.model.Payment
import com.example.model.PaymentType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDepth
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassInputField
import com.example.ui.components.GlassToolbar
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.ParticipantSelectorPanel
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.StatusPaidText
import com.example.ui.theme.StatusPartialText
import com.example.ui.theme.StatusUnpaidText
import com.example.util.ClanFormatters
import com.example.util.DiyahParticipantSelection
import com.example.viewmodel.DiwanWorkspaceData

@Composable
internal fun RecordPaymentDialog(
  caseMember: CaseMember,
  defaultReceiver: String,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (Long, String, String?, String?) -> Unit,
) {
  var amountText by remember { mutableStateOf(caseMember.remainingAmount.toString()) }
  var receiver by remember { mutableStateOf(defaultReceiver) }
  var receipt by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }

  val amount = amountText.toLongOrNull() ?: 0L
  val valid = amount > 0L && amount <= caseMember.remainingAmount && receiver.trim().isNotEmpty()

  GlassDialog(
    onDismissRequest = onDismiss,
    title = "تسجيل دفعة — ${caseMember.memberName}",
    confirmButton = {
      GlassButton(
        onClick = { onSave(amount, receiver, receipt.ifBlank { null }, notes.ifBlank { null }) },
        enabled = valid && !isBusy,
        tone = GlassButtonTone.PRIMARY,
        modifier = Modifier.testTag("payment_save_button"),
      ) {
        Text("حفظ الدفعة")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  ) {
    Column(
      modifier = Modifier
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      GlassCard(depth = GlassDepth.SUBTLE, contentPadding = 12.dp) {
        Text(
          "المتبقي المستحق: ${ClanFormatters.formatIqd(caseMember.remainingAmount)}",
          style = MaterialTheme.typography.labelLarge,
          color = StatusPartialText,
        )
      }
      GlassInputField(
        value = amountText,
        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
        label = "المبلغ المدفوع (د.ع) *",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = {
          if (amount > caseMember.remainingAmount) {
            Text("المبلغ يتجاوز المتبقي المستحق!", color = StatusUnpaidText)
          } else if (amount > 0L) {
            Text(ClanFormatters.formatIqd(amount))
          }
        },
        modifier = Modifier.testTag("payment_amount_input"),
      )
      GlassInputField(
        value = receiver,
        onValueChange = { receiver = it },
        label = "اسم مستلم المبلغ *",
      )
      GlassInputField(
        value = receipt,
        onValueChange = { receipt = it },
        label = "رقم الإيصال (اختياري)",
      )
      GlassInputField(
        value = notes,
        onValueChange = { notes = it },
        label = "ملاحظات (اختياري)",
      )
    }
  }
}

@Composable
internal fun PaymentHistorySheet(
  caseMember: CaseMember,
  payments: List<Payment>,
  reversedIds: Set<String>,
  canReverse: Boolean,
  onDismiss: () -> Unit,
  onReversePayment: (Payment, String) -> Unit,
) {
  var reversingTarget by remember { mutableStateOf<Payment?>(null) }

  GlassBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp)
        .padding(bottom = 24.dp),
    ) {
      Text(
        "سجل دفعات: ${caseMember.memberName}",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        "الحصة: ${ClanFormatters.formatIqd(caseMember.shareAmount)} • المدفوع: ${ClanFormatters.formatIqd(caseMember.paidAmount)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(14.dp))
      if (payments.isEmpty()) {
        EmptyStateView(
          icon = Icons.Outlined.Payments,
          title = "لا توجد دفعات مسجلة",
          subtitle = "لم يتم تسجيل أي دفعة لهذا الفرد في هذه القضية بعد.",
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(payments, key = { it.id }) { p ->
            val isAlreadyReversed = reversedIds.contains(p.id)
            GlassCard(depth = GlassDepth.REGULAR, contentPadding = 12.dp) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    "${p.typeEnum.arabicLabel}: ${ClanFormatters.formatIqd(p.amount)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (p.amount >= 0) StatusPaidText else StatusUnpaidText,
                  )
                  Text(
                    "${ClanFormatters.formatDate(p.paymentDateMillis)} • المستلم: ${p.receiverName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (!p.receiptNumber.isNullOrBlank()) {
                    Text("إيصال: ${p.receiptNumber}", style = MaterialTheme.typography.bodySmall)
                  }
                  if (!p.notes.isNullOrBlank()) {
                    Text("ملاحظات: ${p.notes}", style = MaterialTheme.typography.bodySmall)
                  }
                  Text(
                    "بواسطة: ${p.recordedByName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (canReverse && p.typeEnum == PaymentType.PAYMENT && !isAlreadyReversed) {
                  TextButton(
                    onClick = { reversingTarget = p },
                    colors = ButtonDefaults.textButtonColors(contentColor = StatusUnpaidText),
                  ) {
                    Text("عكس")
                  }
                } else if (isAlreadyReversed) {
                  Text("معكوسة", style = MaterialTheme.typography.labelSmall, color = StatusUnpaidText)
                }
              }
            }
          }
        }
      }
    }
  }

  reversingTarget?.let { p ->
    var reason by remember { mutableStateOf("") }
    GlassDialog(
      onDismissRequest = { reversingTarget = null },
      title = "تأكيد عكس الدفعة",
      confirmButton = {
        GlassButton(
          onClick = {
            onReversePayment(p, reason)
            reversingTarget = null
          },
          enabled = reason.trim().isNotEmpty(),
          tone = GlassButtonTone.DESTRUCTIVE,
        ) {
          Text("تأكيد العكس")
        }
      },
      dismissButton = {
        TextButton(onClick = { reversingTarget = null }) { Text("إلغاء") }
      },
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("سيتم إنشاء قيد عكسي موثق بمبلغ ${ClanFormatters.formatIqd(-p.amount)} وتحديث الرصيد تلقائياً دون حذف السجل الأصلي.")
        GlassInputField(
          value = reason,
          onValueChange = { reason = it },
          label = "سبب العكس / التصحيح *",
          singleLine = false,
        )
      }
    }
  }
}

@Composable
internal fun RefuseMemberDialog(
  caseMember: CaseMember,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (String, String?) -> Unit,
) {
  var reason by remember { mutableStateOf(caseMember.refusalReason.orEmpty()) }
  var notes by remember { mutableStateOf(caseMember.refusalNotes.orEmpty()) }
  GlassDialog(
    onDismissRequest = onDismiss,
    title = "تسجيل امتناع عن الدفع",
    confirmButton = {
      GlassButton(
        onClick = { onConfirm(reason.trim(), notes.trim().ifBlank { null }) },
        enabled = !isBusy && reason.trim().length >= 2,
        tone = GlassButtonTone.DESTRUCTIVE,
        modifier = Modifier.testTag("refusal_confirm_button"),
      ) {
        Text("حفظ الامتناع")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  ) {
    Column(
      modifier = Modifier
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        "تبقى حصة «${caseMember.memberName}» (${ClanFormatters.formatIqd(caseMember.remainingAmount)}) ضمن عدد الرؤوس والمبالغ المتبقية غير المحصلة.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      GlassInputField(
        value = reason,
        onValueChange = { reason = it },
        label = "سبب الامتناع *",
        singleLine = false,
        modifier = Modifier.testTag("refusal_reason_input"),
      )
      GlassInputField(
        value = notes,
        onValueChange = { notes = it },
        label = "ملاحظات إدارية (اختياري)",
        singleLine = false,
      )
    }
  }
}

@Composable
internal fun ExemptMemberDialog(
  caseMember: CaseMember,
  defaultApprover: String,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (String, String) -> Unit,
) {
  var reason by remember { mutableStateOf("") }
  var approvedBy by remember { mutableStateOf(defaultApprover) }
  GlassDialog(
    onDismissRequest = onDismiss,
    title = "إعفاء من الدفع — ${caseMember.memberName}",
    confirmButton = {
      GlassButton(
        onClick = { onConfirm(reason.trim(), approvedBy.trim()) },
        enabled = !isBusy && reason.trim().length >= 2 && approvedBy.trim().length >= 2,
        tone = GlassButtonTone.PRIMARY,
        modifier = Modifier.testTag("exempt_confirm_button"),
      ) {
        Text("اعتماد الإعفاء")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  ) {
    Column(
      modifier = Modifier
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        "سيُستبعد الفرد من عدد الرؤوس ومن حسبة الدية ويُصفر المتبقي (${ClanFormatters.formatIqd(caseMember.remainingAmount)}) مع حفظ سجل المدفوعات السابقة وتوثيق القرار.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      GlassInputField(
        value = reason,
        onValueChange = { reason = it },
        label = "سبب الإعفاء *",
        singleLine = false,
        modifier = Modifier.testTag("exempt_reason_input"),
      )
      GlassInputField(
        value = approvedBy,
        onValueChange = { approvedBy = it },
        label = "الجهة المعتمدة *",
        modifier = Modifier.testTag("exempt_approver_input"),
      )
    }
  }
}

@Composable
internal fun ExcludeMemberDialog(
  caseMember: CaseMember,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var reason by remember { mutableStateOf("") }
  GlassDialog(
    onDismissRequest = onDismiss,
    title = "استبعاد إلى «غير مشمول بالدية»",
    confirmButton = {
      GlassButton(
        onClick = { onConfirm(reason.trim().ifBlank { "استبعاد إداري" }) },
        enabled = !isBusy,
        tone = GlassButtonTone.DESTRUCTIVE,
        modifier = Modifier.testTag("exclude_confirm_button"),
      ) {
        Text("تأكيد الاستبعاد")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        if (caseMember.paidAmount > 0L) {
          "سيُستبعد «${caseMember.memberName}» من عدد الرؤوس وإجمالي الدية، وتبقى مدفوعاته السابقة (${ClanFormatters.formatIqd(caseMember.paidAmount)}) محفوظة في السجل."
        } else {
          "سيُصنّف «${caseMember.memberName}» كغير مشمول بالدية ولن يُحسب ضمن عدد الرؤوس أو إجمالي هذه الدية."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      GlassInputField(
        value = reason,
        onValueChange = { reason = it },
        label = "سبب الاستبعاد (اختياري)",
        singleLine = false,
        modifier = Modifier.testTag("exclude_reason_input"),
      )
    }
  }
}

@Composable
internal fun RestoreMemberDialog(
  caseMember: CaseMember,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (Long) -> Unit,
) {
  var shareText by remember { mutableStateOf(caseMember.shareAmount.coerceAtLeast(caseMember.paidAmount).toString()) }
  val parsed = shareText.toLongOrNull() ?: -1L
  GlassDialog(
    onDismissRequest = onDismiss,
    title = "إعادة شمول بالدية — ${caseMember.memberName}",
    confirmButton = {
      GlassButton(
        onClick = { onConfirm(parsed) },
        enabled = !isBusy && parsed >= caseMember.paidAmount,
        tone = GlassButtonTone.PRIMARY,
      ) {
        Text("إعادة الشمول")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        "سيتم تصنيف الفرد كرأس مشمول بالدية مجدداً. المدفوع سابقاً: ${ClanFormatters.formatIqd(caseMember.paidAmount)}.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      GlassInputField(
        value = shareText,
        onValueChange = { shareText = it.filter { ch -> ch.isDigit() } },
        label = "الحصة المطلوبة (د.ع)",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      )
    }
  }
}

@Composable
internal fun AddCaseMembersDialog(
  data: DiwanWorkspaceData,
  diyahCase: DiyahCase,
  currentCountedHeads: Int,
  existingCaseMembers: List<CaseMember>,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onConfirmAdd: (List<DiwanRepository.MemberShareDraft>, String) -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  val currentlyIncludedIds = remember(existingCaseMembers) {
    existingCaseMembers.filter { !it.isExcluded }.map { it.memberId }.toSet()
  }
  val paidByMemberId = remember(existingCaseMembers) {
    existingCaseMembers.associate { it.memberId to it.paidAmount }
  }
  val eligibleMembers: List<Member> = remember(data.members, data.branchesById, data.familiesById, currentlyIncludedIds) {
    DiyahParticipantSelection.filterActiveEligibleMembers(data.members, data.branchesById, data.familiesById)
      .filter { it.id !in currentlyIncludedIds }
  }
  val activeBranches = remember(data.branches) { data.branches.filter { !it.archived } }
  val activeFamilies = remember(data.families) { data.families.filter { !it.archived } }
  val branchNamesById = remember(data.branches) { data.branches.associate { it.id to it.name } }
  val familyNamesById = remember(data.families) { data.families.associate { it.id to it.name } }

  val adultThreshold = ClanFormatters.effectiveAdultAgeThreshold(data.settings.adultAgeThreshold)
  val initialShare = if (currentCountedHeads > 0) diyahCase.targetAmount / currentCountedHeads.toLong() else 0L
  var selection by remember { mutableStateOf(DiyahParticipantSelection()) }
  var uniformShareText by remember { mutableStateOf(if (initialShare > 0L) initialShare.toString() else "") }
  val resolved = remember(eligibleMembers, selection, adultThreshold) {
    selection.resolveIncludedMembers(eligibleMembers, adultThreshold)
  }
  val shareLong = uniformShareText.filter { it.isDigit() }.toLongOrNull() ?: 0L
  val projectedHeads = currentCountedHeads + resolved.size
  val suggestedPerHeadAfterAdd = if (projectedHeads > 0) diyahCase.targetAmount / projectedHeads.toLong() else 0L

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.92f)
        .padding(12.dp)
        .clip(RoundedCornerShape(26.dp)),
      shape = RoundedCornerShape(26.dp),
      border = BorderStroke(1.dp, glass.specularTopRim),
      color = Color.Transparent,
    ) {
      LiquidGlassAmbientBackground {
        Scaffold(
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          topBar = {
            GlassToolbar(
              title = "إضافة مشمولين للدية",
              actions = {
                IconButton(onClick = onDismiss) {
                  Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                }
              },
            )
          },
        ) { innerPadding ->
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(innerPadding),
          ) {
            ParticipantSelectorPanel(
              eligibleMembers = eligibleMembers,
              branches = activeBranches,
              families = activeFamilies,
              branchesById = data.branchesById,
              familiesById = data.familiesById,
              selection = selection,
              onSelectionChange = { selection = it },
              adultThreshold = adultThreshold,
              modifier = Modifier.weight(1f),
            )
            HorizontalDivider(
              thickness = 0.75.dp,
              color = glass.specularBottomRim,
            )
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(glass.glassElevated)
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                GlassInputField(
                  value = uniformShareText,
                  onValueChange = { uniformShareText = it.filter { ch -> ch.isDigit() } },
                  label = "حصة كل رأس مضاف (د.ع)",
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  supportingText = {
                    if (shareLong > 0L) Text(ClanFormatters.formatIqd(shareLong))
                  },
                  modifier = Modifier.weight(1f).testTag("add_case_members_share_input"),
                )
                if (suggestedPerHeadAfterAdd > 0L) {
                  TextButton(onClick = { uniformShareText = suggestedPerHeadAfterAdd.toString() }) {
                    Text("على الرؤوس ($projectedHeads)")
                  }
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                GlassButton(
                  onClick = onDismiss,
                  tone = GlassButtonTone.OUTLINED,
                  modifier = Modifier.weight(1f),
                ) {
                  Text("إلغاء")
                }
                GlassButton(
                  onClick = {
                    val drafts = resolved.map { m ->
                      val minPaid = paidByMemberId[m.id] ?: 0L
                      DiwanRepository.MemberShareDraft(
                        member = m,
                        branchName = branchNamesById[m.branchId] ?: "فخذ",
                        familyName = familyNamesById[m.familyId] ?: "عائلة",
                        shareAmount = maxOf(shareLong, minPaid),
                      )
                    }
                    val summary = selection.activeMethodsSummary(branchNamesById, familyNamesById)
                    onConfirmAdd(drafts, summary)
                  },
                  enabled = !isBusy && resolved.isNotEmpty(),
                  tone = GlassButtonTone.PRIMARY,
                  modifier = Modifier.weight(2f).testTag("add_case_members_confirm"),
                ) {
                  Text("إضافة (${resolved.size}) رأس")
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun EditCaseDialog(
  diyahCase: DiyahCase,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (String, String?, Long) -> Unit,
) {
  var title by remember(diyahCase.id) { mutableStateOf(diyahCase.title) }
  var description by remember(diyahCase.id) { mutableStateOf(diyahCase.description.orEmpty()) }
  var targetText by remember(diyahCase.id) { mutableStateOf(diyahCase.targetAmount.toString()) }

  val targetAmount = targetText.filter { it.isDigit() }.toLongOrNull() ?: 0L
  val valid = title.trim().length >= 2 && targetAmount > 0L

  GlassDialog(
    onDismissRequest = onDismiss,
    title = "تعديل بيانات الدية",
    confirmButton = {
      GlassButton(
        onClick = { onSave(title.trim(), description.trim().ifBlank { null }, targetAmount) },
        enabled = !isBusy && valid,
        tone = GlassButtonTone.PRIMARY,
        modifier = Modifier.testTag("edit_case_save_button"),
      ) {
        Text("حفظ التعديلات")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  ) {
    Column(
      modifier = Modifier
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      GlassInputField(
        value = title,
        onValueChange = { title = it },
        label = "اسم الدية أو القضية *",
        modifier = Modifier.testTag("edit_case_title_input"),
      )
      GlassInputField(
        value = targetText,
        onValueChange = { targetText = it.filter { ch -> ch.isDigit() } },
        label = "المبلغ المستهدف (د.ع) *",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = {
          if (targetAmount > 0L) Text(ClanFormatters.formatIqd(targetAmount))
        },
        modifier = Modifier.testTag("edit_case_target_input"),
      )
      GlassInputField(
        value = description,
        onValueChange = { description = it },
        label = "الوصف (اختياري — اتركه فارغاً للمسح)",
        singleLine = false,
        minLines = 2,
        modifier = Modifier.testTag("edit_case_description_input"),
      )
    }
  }
}

@Composable
internal fun CancelCaseDialog(
  diyahCase: DiyahCase,
  includedCount: Int,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onConfirmCancel: (String) -> Unit,
) {
  var reason by remember { mutableStateOf("") }
  val valid = reason.trim().length >= 3

  GlassDialog(
    onDismissRequest = onDismiss,
    title = "تأكيد إلغاء الدية",
    confirmButton = {
      GlassButton(
        onClick = { onConfirmCancel(reason.trim()) },
        enabled = !isBusy && valid,
        tone = GlassButtonTone.DESTRUCTIVE,
        modifier = Modifier.testTag("cancel_case_confirm_button"),
      ) {
        Text("تأكيد الإلغاء")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("تراجع") }
    },
  ) {
    Column(
      modifier = Modifier
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        "سيتم إلغاء الدية «${diyahCase.title}» (${diyahCase.referenceNumber}) وحذف $includedCount سجل حصة مرتبط بها لعدم وجود أي تحصيلات مالية، مع توثيق السبب في سجل التدقيق.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      GlassInputField(
        value = reason,
        onValueChange = { reason = it },
        label = "سبب الإلغاء *",
        singleLine = false,
        minLines = 2,
        modifier = Modifier.testTag("cancel_case_reason_input"),
      )
    }
  }
}
