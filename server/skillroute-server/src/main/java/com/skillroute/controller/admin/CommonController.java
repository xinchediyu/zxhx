package com.skillroute.controller.admin;

import com.skillroute.constant.ErrorCode;
import com.skillroute.constant.MessageConstant;
import com.skillroute.result.R;
import com.skillroute.utils.AliOssUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 通用接口类
 */
@RestController
@RequestMapping("/api/admin/common")
@Slf4j
@Tag(name = "通用接口")
@RequiredArgsConstructor
public class CommonController {
    AliOssUtil aliOssUtil;
    /**
     * 文件上传
     * @param file
     * @return
     */
    @PostMapping("/upload")
    @Operation(summary ="文件上传")
    public R<String> upload(MultipartFile file){
        log.info("文件上传：{}",file);
        try {
            //1.获取原文件名称
            String originalFilename = file.getOriginalFilename();
            //2.利用UUID生成随机字符串
            UUID uuid = UUID.randomUUID();
            //3.拼接出新的文件名
            String fileName=uuid+originalFilename.substring(originalFilename.lastIndexOf("."));
            //4.获取当前的时间并将时间格式化
            String dir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
            //5.将文件名拼接到一个文件夹里面
            String objectName=dir+"/"+fileName;
            //6.调用阿里云OSS文件存储服务，将该文件存储到文件服务器当中，并返回该文件的在线地址
            String fileURL = aliOssUtil.upload(file.getBytes(), objectName);
            return R.ok(fileURL);
        } catch (Exception e) {
            log.error("文件上传失败：{}",e);
        }
        return R.fail(ErrorCode.NOT_FOUND,MessageConstant.UPLOAD_FAILED);
    }
}
