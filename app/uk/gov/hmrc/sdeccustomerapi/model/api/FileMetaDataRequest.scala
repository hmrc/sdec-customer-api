/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.sdeccustomerapi.model.api

import play.api.libs.functional.syntax.*
import play.api.libs.json.*
import uk.gov.hmrc.sdeccustomerapi.model.{FileMetadata, ThreadReference}

final case class FileMetadataRequest(
  filename: String,
  s3Bucket: String,
  fileKey:  String,
  fileEtag: String,
  fileSize: Long,
  fileType: String
) {
  def toFileMetadata(threadReference: ThreadReference): FileMetadata =
    FileMetadata(
      threadReference.value,
      filename,
      s3Bucket,
      fileKey,
      fileEtag,
      fileSize,
      fileType
    )
}

object FileMetadataRequest {
  given reads: Reads[FileMetadataRequest] = (
    (__ \ "filename").read[String] and
      (__ \ "s3Bucket").read[String] and
      (__ \ "fileKey").read[String] and
      (__ \ "fileEtag").read[String] and
      (__ \ "fileSize").read[Long] and
      (__ \ "fileType").read[String]
  )(FileMetadataRequest.apply _)
}
